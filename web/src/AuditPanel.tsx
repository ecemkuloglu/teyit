import type { ReactNode } from 'react';
import type { AuditEvent, Check, SourceFacts } from './api';
import { date, money, shortId, time } from './format';

type Draft = Extract<AuditEvent, { type: 'LLM_DRAFT' }>;
type Verification = Extract<AuditEvent, { type: 'VERIFICATION' }>;

/** Bir LLM taslağı ve onun doğrulaması tek kartta gösterilir. */
type Item = { kind: 'event'; event: AuditEvent } | { kind: 'draft'; draft: Draft; verification: Verification | null };

function group(events: AuditEvent[]): Item[] {
  const items: Item[] = [];
  for (let i = 0; i < events.length; i++) {
    const e = events[i];
    if (e.type === 'LLM_DRAFT') {
      const next = events[i + 1];
      const verification = next?.type === 'VERIFICATION' ? next : null;
      items.push({ kind: 'draft', draft: e, verification });
      if (verification) i++;
    } else {
      items.push({ kind: 'event', event: e });
    }
  }
  return items;
}

const KIND_LABEL: Record<Check['kind'], string> = {
  AMOUNT: 'Tutar',
  DATE: 'Tarih',
  INSTALLMENT_COUNT: 'Taksit sayısı',
};

const PROBLEM_LABEL: Record<NonNullable<Check['problem']>, string> = {
  NOT_IN_SOURCE: 'Kaynakta yok',
  PLAN_MISMATCH: 'Başka plana ait',
};

const IDENTITY_OUTCOME: Record<string, string> = {
  VERIFIED: 'Doğrulandı',
  INCOMPLETE: 'Eksik bilgi (deneme sayılmadı)',
  MISMATCH: 'Eşleşmedi',
  LOCKED: 'Kilitlendi',
};

const HANDOFF_REASON: Record<string, string> = {
  USER_REQUEST: 'Müşteri istedi',
  VULNERABILITY: 'Hassas durum',
  VERIFICATION_FAILED: 'Doğrulama iki kez başarısız',
};

interface Props {
  events: AuditEvent[];
  conversationId: string | null;
}

export function AuditPanel({ events, conversationId }: Props) {
  if (!conversationId) {
    return (
      <div className="empty">
        <p>Konuşma başlayınca her adım burada görünür.</p>
        <p className="muted">Müşteri mesajı, LLM taslağı, taslaktaki her rakamın kontrolü ve müşteriye giden cevap.</p>
      </div>
    );
  }

  return (
    <div className="audit">
      <p className="muted small">
        Konuşma <code>{shortId(conversationId)}</code> · {events.length} kayıt · kayıtlar değiştirilemez
      </p>
      <ol className="timeline">
        {group(events).map((item, i) =>
          item.kind === 'draft' ? (
            <DraftCard key={i} draft={item.draft} verification={item.verification} />
          ) : (
            <EventRow key={i} event={item.event} />
          ),
        )}
      </ol>
    </div>
  );
}

function Row({ tone, title, at, children }: { tone: string; title: string; at: string; children?: ReactNode }) {
  return (
    <li className={`event tone-${tone}`}>
      <div className="event-head">
        <span className="event-title">{title}</span>
        <span className="event-time">{time(at)}</span>
      </div>
      {children && <div className="event-body">{children}</div>}
    </li>
  );
}

function EventRow({ event }: { event: AuditEvent }) {
  switch (event.type) {
    case 'CONVERSATION_STARTED':
      return <Row tone="neutral" title="Konuşma başladı" at={event.createdAt}>Borç kaydı #{event.payload.accountId}</Row>;
    case 'USER_MESSAGE':
      return (
        <Row tone="neutral" title="Müşteri mesajı" at={event.createdAt}>
          <q>{event.payload.text}</q>
        </Row>
      );
    case 'IDENTITY_CHECK':
      return (
        <Row tone={event.payload.outcome === 'VERIFIED' ? 'ok' : event.payload.outcome === 'INCOMPLETE' ? 'neutral' : 'bad'} title="Kimlik kontrolü" at={event.createdAt}>
          {IDENTITY_OUTCOME[event.payload.outcome]} · hatalı deneme: {event.payload.failedAttempts}/3
          <div className="muted small">Girilen bilgiler kaydedilmez; mesajdaki rakamlar gizlenir.</div>
        </Row>
      );
    case 'HANDOFF':
      return (
        <Row tone="warn" title="Temsilciye devir" at={event.createdAt}>
          {HANDOFF_REASON[event.payload.reason]}
        </Row>
      );
    case 'REPLY_SENT':
      return (
        <Row tone={event.payload.source === 'llm' ? 'ok' : 'neutral'} title="Müşteriye giden cevap" at={event.createdAt}>
          <q>{event.payload.text}</q>
          <div className="muted small">{event.payload.source === 'llm' ? 'Doğrulanmış LLM cevabı' : 'Sabit metin (LLM kullanılmadı)'}</div>
        </Row>
      );
    default:
      return null;
  }
}

function DraftCard({ draft, verification }: { draft: Draft; verification: Verification | null }) {
  const passed = verification?.payload.passed ?? false;
  const checks = verification?.payload.checks ?? [];

  return (
    <li className={`event draft tone-${passed ? 'ok' : 'bad'}`}>
      <div className="event-head">
        <span className="event-title">
          LLM taslağı {draft.payload.attempt > 1 && `· ${draft.payload.attempt}. deneme`}
          <span className={`verdict ${passed ? 'ok' : 'bad'}`}>{passed ? 'Doğrulandı' : 'Engellendi'}</span>
        </span>
        <span className="event-time">{time(draft.createdAt)}</span>
      </div>
      <div className="event-body">
        {draft.payload.correction && (
          <div className="correction">
            <span className="small strong">LLM'e verilen düzeltme notu</span>
            <pre>{draft.payload.correction}</pre>
          </div>
        )}
        <p className="draft-text">
          <Highlighted text={draft.payload.text} checks={checks} />
        </p>
        {checks.length === 0 ? (
          <p className="muted small">Taslakta kontrol edilecek rakam yok.</p>
        ) : (
          <table className="checks">
            <thead>
              <tr>
                <th>Cevapta</th>
                <th>Tür</th>
                <th>Kaynak</th>
              </tr>
            </thead>
            <tbody>
              {checks.map((c, i) => (
                <tr key={i} className={c.problem ? 'bad' : 'ok'}>
                  <td>
                    <span className="mark">{c.problem ? '✕' : '✓'}</span> {c.text}
                  </td>
                  <td>{KIND_LABEL[c.kind]}</td>
                  <td>
                    {c.problem && <strong>{PROBLEM_LABEL[c.problem]}</strong>}
                    {c.problem && c.sourceLabel && ' · '}
                    {c.sourceLabel ?? (c.problem ? '' : '—')}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {verification && <Facts facts={verification.payload.facts} />}
      </div>
    </li>
  );
}

/** Taslaktaki her kontrol edilen değeri yeşil ya da kırmızıyla işaretler. */
function Highlighted({ text, checks }: { text: string; checks: Check[] }) {
  const parts: ReactNode[] = [];
  let cursor = 0;
  [...checks]
    .sort((a, b) => a.start - b.start)
    .forEach((c, i) => {
      if (c.start < cursor) return;
      parts.push(text.slice(cursor, c.start));
      parts.push(
        <mark key={i} className={c.problem ? 'bad' : 'ok'} title={c.problem ? PROBLEM_LABEL[c.problem] : c.sourceLabel ?? ''}>
          {text.slice(c.start, c.end)}
        </mark>,
      );
      cursor = c.end;
    });
  parts.push(text.slice(cursor));
  return <>{parts}</>;
}

/** Doğrulamada bakılan kaynak veri: "neye bakarak söyledi". */
function Facts({ facts }: { facts: SourceFacts }) {
  const total = Object.keys(facts.amounts).length + Object.keys(facts.dates).length + Object.keys(facts.installmentCounts).length;
  return (
    <details className="facts">
      <summary>Bakılan kaynak veri ({total} değer)</summary>
      <dl>
        {Object.entries(facts.installmentCounts).map(([label, v]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{v}</dd>
          </div>
        ))}
        {Object.entries(facts.amounts).map(([label, v]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{money(v)}</dd>
          </div>
        ))}
        {Object.entries(facts.dates).map(([label, v]) => (
          <div key={label}>
            <dt>{label}</dt>
            <dd>{date(v)}</dd>
          </div>
        ))}
      </dl>
    </details>
  );
}
