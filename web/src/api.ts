// Backend API'si. Geliştirmede Vite, Docker'da nginx /api'yi backend'e yönlendirir.

export type IdentityStatus = 'PENDING' | 'VERIFIED' | 'LOCKED';

export interface Account {
  id: number;
  customerName: string;
}

export interface Started {
  id: string;
  greeting: string;
}

export interface Reply {
  text: string;
  blocked: boolean;
  identity: IdentityStatus;
  handedOff: boolean;
}

export type CheckKind = 'AMOUNT' | 'DATE' | 'INSTALLMENT_COUNT';
export type Problem = 'NOT_IN_SOURCE' | 'PLAN_MISMATCH';

export interface Check {
  kind: CheckKind;
  text: string;
  start: number;
  end: number;
  value: string;
  sourceLabel: string | null;
  problem: Problem | null;
}

export interface SourceFacts {
  amounts: Record<string, number>;
  dates: Record<string, string>;
  installmentCounts: Record<string, number>;
  groups: Record<string, string>;
}

export type HandoffReason = 'USER_REQUEST' | 'VULNERABILITY' | 'VERIFICATION_FAILED';

export interface HandoffSummary {
  reason: HandoffReason;
  identity: IdentityStatus;
  accountId: number;
  totalDebt: number;
  dueDate: string;
  recentMessages: string[];
  blockedDraft: string | null;
  violations: string[];
}

/** Denetim kaydındaki olaylar; payload türe göre değişir. */
export type AuditEvent =
  | { type: 'CONVERSATION_STARTED'; createdAt: string; payload: { accountId: number } }
  | { type: 'USER_MESSAGE'; createdAt: string; payload: { text: string } }
  | {
      type: 'IDENTITY_CHECK';
      createdAt: string;
      payload: { outcome: 'VERIFIED' | 'INCOMPLETE' | 'MISMATCH' | 'LOCKED'; status: IdentityStatus; failedAttempts: number };
    }
  | {
      type: 'LLM_DRAFT';
      createdAt: string;
      payload: { provider: string; attempt: number; text: string; correction?: string };
    }
  | {
      type: 'VERIFICATION';
      createdAt: string;
      payload: { attempt: number; passed: boolean; facts: SourceFacts; checks: Check[] };
    }
  | { type: 'HANDOFF'; createdAt: string; payload: HandoffSummary }
  | { type: 'REPLY_SENT'; createdAt: string; payload: { text: string; blocked: boolean; source: 'llm' | 'fixed' } };

export interface Handoff {
  id: number;
  conversationId: string;
  reason: HandoffReason;
  createdAt: string;
  summary: HandoffSummary;
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  });
  if (!response.ok) {
    throw new Error(`${init?.method ?? 'GET'} ${path} → ${response.status}`);
  }
  return response.json() as Promise<T>;
}

export const api = {
  accounts: () => request<Account[]>('/accounts'),
  start: (accountId: number) =>
    request<Started>('/conversations', { method: 'POST', body: JSON.stringify({ accountId }) }),
  send: (conversationId: string, text: string) =>
    request<Reply>(`/conversations/${conversationId}/messages`, {
      method: 'POST',
      body: JSON.stringify({ text }),
    }),
  audit: (conversationId: string) => request<AuditEvent[]>(`/conversations/${conversationId}/audit`),
  handoffs: () => request<Handoff[]>('/handoffs'),
};
