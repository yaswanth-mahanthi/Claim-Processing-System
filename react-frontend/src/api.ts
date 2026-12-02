export interface User {
  userId: number;
  username: string;
  email: string;
  role: string;
  status: string;
}

export interface Claim {
  claimId: number;
  claimReference: string;
  userId: number;
  emailId: string;
  claimDate: string;
  claimAmount: number;
  policyNumber: string;
  incidentDate: string;
  deductibleAmount: number;
  coverageLimit: number;
  approvedPayoutAmount: number | null;
  claimType: string;
  description: string;
  claimStatus: string;
  reviewNote: string | null;
  lastUpdated: string;
}

export interface ClaimAudit {
  fromStatus: string | null;
  toStatus: string;
  actorUsername: string;
  remarks: string | null;
  timestamp: string;
}

export interface TriageResult {
  completenessScore: number;
  missingFields: string[];
  priority: string;
  rationale: string;
  engine: string;
}

interface ApiErrorBody {
  message?: string;
  fieldErrors?: Record<string, string>;
}

const apiBase = import.meta.env.VITE_API_BASE_URL ?? "/api";

async function request<T>(path: string, init: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body) headers.set("Content-Type", "application/json");
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(`${apiBase}${path}`, { ...init, headers });
  if (!response.ok) {
    const body = (await response.json().catch(() => ({}))) as ApiErrorBody;
    const fieldMessages = body.fieldErrors
      ? Object.values(body.fieldErrors).join(" ")
      : "";
    throw new Error(fieldMessages || body.message || `Request failed (${response.status})`);
  }
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export const api = {
  register: (input: { username: string; email: string; password: string }) =>
    request<User>("/users/register", { method: "POST", body: JSON.stringify(input) }),
  login: (input: { username: string; password: string }) =>
    request<{ token: string; user: User }>("/users/login", {
      method: "POST",
      body: JSON.stringify(input),
    }),
  claims: (token: string, status: string) =>
    request<Claim[]>(`/claims${status ? `?status=${encodeURIComponent(status)}` : ""}`, {}, token),
  createClaim: (
    token: string,
    input: {
      claimType: string;
      claimAmount: number;
      emailId: string;
      description: string;
      policyNumber: string;
      incidentDate: string;
    },
  ) =>
    request<Claim>("/claims", { method: "POST", body: JSON.stringify(input) }, token),
  triage: (
    token: string,
    input: {
      claimType: string;
      claimAmount: number;
      emailId: string;
      description: string;
      policyNumber: string;
      incidentDate: string;
      documentTypes: string[];
    },
  ) =>
    request<TriageResult>("/claims/triage", { method: "POST", body: JSON.stringify(input) }, token),
  history: (token: string, claimId: number) =>
    request<ClaimAudit[]>(`/claims/${claimId}/history`, {}, token),
  review: (
    token: string,
    claimId: number,
    status: string,
    reviewNote: string,
    approvedPayoutAmount?: number,
  ) =>
    request<Claim>(
      `/claims/${claimId}/review`,
      { method: "POST", body: JSON.stringify({ status, reviewNote, approvedPayoutAmount }) },
      token,
    ),
};
