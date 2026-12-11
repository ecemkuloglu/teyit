import type { Handoff } from './api';
import { date, money, shortId, time } from './format';

const REASON: Record<Handoff['reason'], { label: string; tone: string }> = {
  USER_REQUEST: { label: 'Müşteri istedi', tone: 'neutral' },
  VULNERABILITY: { label: 'Hassas durum', tone: 'bad' },
  VERIFICATION_FAILED: { label: 'Doğrulama başarısız', tone: 'warn' },
};

const IDENTITY: Record<string, string> = {
  PENDING: 'Doğrulanmadı',
  VERIFIED: 'Doğrulandı',
  LOCKED: 'Kilitli',
};

interface Props {
  handoffs: Handoff[];
  onRefresh: () => void;
}

export function HandoffQueue({ handoffs, onRefresh }: Props) {
  return (
    <div className="queue">
      <div className="queue-head">
        <p className="muted small">Özetler LLM'e yazdırılmaz, kayıtlardan kurulur.</p>
        <button className="ghost" onClick={onRefresh}>
          Yenile
        </button>
      </div>
      {handoffs.length === 0 && (
        <div className="empty">
          <p>Kuyruk boş.</p>
          <p className="muted">"Temsilci", "Hassas durum" ya da "12 taksit" senaryolarını deneyin.</p>
        </div>
      )}
      {[...handoffs].reverse().map((h) => {
        const reason = REASON[h.reason];
        const s = h.summary;
        return (
          <article key={h.id} className="handoff-card">
            <header>
              <span className={`pill tone-${reason.tone}`}>{reason.label}</span>
              <span className="muted small">
                Konuşma <code>{shortId(h.conversationId)}</code> · {time(h.createdAt)}
              </span>
            </header>
            <dl className="summary-grid">
              <div>
                <dt>Kimlik</dt>
                <dd>{IDENTITY[s.identity]}</dd>
              </div>
              <div>
                <dt>Toplam borç</dt>
                <dd>{money(s.totalDebt)}</dd>
              </div>
              <div>
                <dt>Son ödeme</dt>
                <dd>{date(s.dueDate)}</dd>
              </div>
            </dl>
            {s.identity !== 'VERIFIED' && <p className="callout warn small">Kimlik doğrulanmadı: temsilci görüşmeye kimlik doğrulayarak başlamalı.</p>}
            {s.blockedDraft && (
              <div className="callout bad">
                <span className="small strong">Engellenen son taslak</span>
                <q>{s.blockedDraft}</q>
                <ul>
                  {s.violations.map((v) => (
                    <li key={v}>{v}</li>
                  ))}
                </ul>
              </div>
            )}
            <div className="transcript">
              <span className="small strong">Son mesajlar</span>
              <ul>
                {s.recentMessages.map((m, i) => (
                  <li key={i} className={m.startsWith('Müşteri:') ? 'from-user' : 'from-assistant'}>
                    {m}
                  </li>
                ))}
              </ul>
            </div>
          </article>
        );
      })}
    </div>
  );
}
