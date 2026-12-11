import { useEffect, useRef, useState, type FormEvent } from 'react';
import type { Account, IdentityStatus } from './api';

export interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
  blocked?: boolean;
  handedOff?: boolean;
}

/** Demo verisindeki kimlik bilgileri (DemoAccounts). Gerçek bir arayüzde olmaz. */
const DEMO_IDENTITY: Record<string, string> = {
  'Demo Müşteri A': '4821, 15.03.1985',
  'Demo Müşteri B': '7390, 02.11.1990',
};

const SCENARIOS: { label: string; text: (identity: string) => string; hint: string }[] = [
  { label: 'Kimliği doğrula', text: (id) => id, hint: 'Doğru kimlik bilgileri' },
  { label: 'Yanlış kimlik', text: () => '1111, 01.01.1980', hint: '3 hatada konuşma kilitlenir' },
  { label: 'Borcum ne kadar?', text: () => 'Borcum ne kadar?', hint: 'Doğrulanmış cevap' },
  { label: 'Taksit seçenekleri', text: () => 'Taksit yapabilir misiniz?', hint: 'Kural motorunun planları' },
  { label: '3 taksit', text: () => '3 taksit olur mu?', hint: 'Plan tutarları ve tarihleri' },
  { label: 'İndirim', text: () => 'İndirim yapar mısınız?', hint: 'Uydurma → engel → düzeltme' },
  { label: '12 taksit', text: () => '12 taksit yapar mısınız?', hint: 'Uydurma → iki engel → devir' },
  { label: 'Temsilci', text: () => 'Bir temsilciyle görüşmek istiyorum', hint: 'İnsana devir' },
  { label: 'Hassas durum', text: () => 'Annem vefat etti, şu an ödeyemiyorum', hint: 'Özenli devir' },
];

const IDENTITY_LABEL: Record<IdentityStatus, string> = {
  PENDING: 'Kimlik bekleniyor',
  VERIFIED: 'Kimlik doğrulandı',
  LOCKED: 'Kilitlendi',
};

interface Props {
  accounts: Account[];
  account: Account | null;
  onAccountChange: (id: number) => void;
  onStart: () => void;
  conversationId: string | null;
  messages: ChatMessage[];
  identity: IdentityStatus;
  handedOff: boolean;
  sending: boolean;
  onSend: (text: string) => void;
}

export function Chat(props: Props) {
  const { accounts, account, conversationId, messages, identity, handedOff, sending } = props;
  const [draft, setDraft] = useState('');
  const bottom = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottom.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages, sending]);

  function submit(e: FormEvent) {
    e.preventDefault();
    const text = draft.trim();
    if (!text) return;
    props.onSend(text);
    setDraft('');
  }

  const demoIdentity = account ? DEMO_IDENTITY[account.customerName] : undefined;

  return (
    <div className="chat">
      <div className="chat-controls">
        <label>
          Borç kaydı
          <select value={account?.id ?? ''} onChange={(e) => props.onAccountChange(Number(e.target.value))}>
            {accounts.map((a) => (
              <option key={a.id} value={a.id}>
                {a.customerName}
              </option>
            ))}
          </select>
        </label>
        <button className="primary" onClick={props.onStart} disabled={!account}>
          {conversationId ? 'Yeni konuşma' : 'Konuşmayı başlat'}
        </button>
      </div>

      {demoIdentity && (
        <p className="demo-note">
          Demo kimlik bilgileri: <code>{demoIdentity}</code>
        </p>
      )}

      {conversationId && (
        <div className="status-row">
          <span className={`pill identity-${identity.toLowerCase()}`}>{IDENTITY_LABEL[identity]}</span>
          {handedOff && <span className="pill handoff">Temsilciye devredildi</span>}
        </div>
      )}

      <div className="messages" aria-live="polite">
        {!conversationId && (
          <div className="empty">
            <p>Bir borç kaydı seçip konuşmayı başlatın.</p>
            <p className="muted">Asistan önce kimlik doğrular; doğrulanmadan borç bilgisi vermez.</p>
          </div>
        )}
        {messages.map((m, i) => (
          <div key={i} className={`bubble-row ${m.role}`}>
            <div className={`bubble ${m.role}`}>
              {m.text}
              {m.role === 'assistant' && m.blocked && !m.handedOff && (
                <span className="bubble-note warn">İlk taslak engellendi, düzeltilmiş cevap gönderildi</span>
              )}
              {m.role === 'assistant' && m.blocked && m.handedOff && (
                <span className="bubble-note bad">Taslaklar engellendi, konuşma devredildi</span>
              )}
            </div>
          </div>
        ))}
        {sending && (
          <div className="bubble-row assistant">
            <div className="bubble assistant typing">
              <span />
              <span />
              <span />
            </div>
          </div>
        )}
        <div ref={bottom} />
      </div>

      {conversationId && (
        <div className="scenarios">
          {SCENARIOS.map((s) => (
            <button
              key={s.label}
              className="chip"
              title={s.hint}
              disabled={sending}
              onClick={() => props.onSend(s.text(demoIdentity ?? ''))}
            >
              {s.label}
            </button>
          ))}
        </div>
      )}

      <form className="composer" onSubmit={submit}>
        <input
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          placeholder={conversationId ? 'Mesajınızı yazın…' : 'Önce konuşmayı başlatın'}
          disabled={!conversationId || sending}
          aria-label="Mesaj"
        />
        <button className="primary" type="submit" disabled={!conversationId || sending || !draft.trim()}>
          Gönder
        </button>
      </form>
    </div>
  );
}
