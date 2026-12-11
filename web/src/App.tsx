import { useCallback, useEffect, useState } from 'react';
import { api, type Account, type AuditEvent, type Handoff, type IdentityStatus } from './api';
import { Chat, type ChatMessage } from './Chat';
import { AuditPanel } from './AuditPanel';
import { HandoffQueue } from './HandoffQueue';

type Tab = 'audit' | 'handoffs';

export function App() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [accountId, setAccountId] = useState<number | null>(null);
  const [conversationId, setConversationId] = useState<string | null>(null);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [identity, setIdentity] = useState<IdentityStatus>('PENDING');
  const [handedOff, setHandedOff] = useState(false);
  const [sending, setSending] = useState(false);
  const [audit, setAudit] = useState<AuditEvent[]>([]);
  const [handoffs, setHandoffs] = useState<Handoff[]>([]);
  const [tab, setTab] = useState<Tab>('audit');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .accounts()
      .then((list) => {
        setAccounts(list);
        if (list.length > 0) setAccountId(list[0].id);
      })
      .catch(() => setError('Backend\'e ulaşılamadı. Backend çalışıyor mu? (http://localhost:8080)'));
  }, []);

  const refreshHandoffs = useCallback(() => {
    api.handoffs().then(setHandoffs).catch(() => undefined);
  }, []);

  const refreshAudit = useCallback(async (id: string) => {
    setAudit(await api.audit(id));
  }, []);

  useEffect(() => {
    refreshHandoffs();
  }, [refreshHandoffs]);

  async function startConversation() {
    if (accountId === null) return;
    setError(null);
    try {
      const started = await api.start(accountId);
      setConversationId(started.id);
      setMessages([{ role: 'assistant', text: started.greeting }]);
      setIdentity('PENDING');
      setHandedOff(false);
      await refreshAudit(started.id);
      setTab('audit');
    } catch (e) {
      setError(String(e));
    }
  }

  async function send(text: string) {
    if (!conversationId || sending) return;
    setSending(true);
    setError(null);
    setMessages((m) => [...m, { role: 'user', text }]);
    try {
      const reply = await api.send(conversationId, text);
      setMessages((m) => [...m, { role: 'assistant', text: reply.text, blocked: reply.blocked, handedOff: reply.handedOff }]);
      setIdentity(reply.identity);
      setHandedOff(reply.handedOff);
      await refreshAudit(conversationId);
      if (reply.handedOff) refreshHandoffs();
    } catch (e) {
      setError(String(e));
    } finally {
      setSending(false);
    }
  }

  const account = accounts.find((a) => a.id === accountId) ?? null;

  return (
    <div className="app">
      <header className="topbar">
        <div className="brand">
          <span className="logo" aria-hidden>
            ✓
          </span>
          <div>
            <h1>Teyit</h1>
            <p>Doğrulamalı tahsilat asistanı · demo</p>
          </div>
        </div>
        <p className="tagline">LLM hiçbir rakamı kendisi söylemez: her tutar, tarih ve taksit müşteriye gitmeden önce kaynak veriyle doğrulanır.</p>
      </header>

      {error && <div className="error">{error}</div>}

      <main className="columns">
        <section className="panel">
          <div className="panel-head">
            <h2>Müşteri ekranı</h2>
            <span className="muted">Müşterinin gördüğü</span>
          </div>
          <Chat
            accounts={accounts}
            account={account}
            onAccountChange={setAccountId}
            onStart={startConversation}
            conversationId={conversationId}
            messages={messages}
            identity={identity}
            handedOff={handedOff}
            sending={sending}
            onSend={send}
          />
        </section>

        <section className="panel">
          <div className="panel-head">
            <div className="tabs" role="tablist">
              <button role="tab" aria-selected={tab === 'audit'} className={tab === 'audit' ? 'active' : ''} onClick={() => setTab('audit')}>
                Denetim kaydı
              </button>
              <button
                role="tab"
                aria-selected={tab === 'handoffs'}
                className={tab === 'handoffs' ? 'active' : ''}
                onClick={() => {
                  setTab('handoffs');
                  refreshHandoffs();
                }}
              >
                Temsilci kuyruğu {handoffs.length > 0 && <span className="count">{handoffs.length}</span>}
              </button>
            </div>
            <span className="muted">Bankanın gördüğü</span>
          </div>
          {tab === 'audit' ? (
            <AuditPanel events={audit} conversationId={conversationId} />
          ) : (
            <HandoffQueue handoffs={handoffs} onRefresh={refreshHandoffs} />
          )}
        </section>
      </main>
    </div>
  );
}
