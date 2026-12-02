import { useCallback, useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";
import { api } from "./api";
import type { Claim, ClaimAudit, TriageResult, User } from "./api";
import { formatCurrency } from "./utils";

interface Session {
  token: string;
  user: User;
}

const sessionKey = "claimflow-session";

function readSession(): Session | null {
  try {
    const stored = localStorage.getItem(sessionKey);
    return stored ? (JSON.parse(stored) as Session) : null;
  } catch {
    return null;
  }
}

export default function App() {
  const [session, setSession] = useState<Session | null>(readSession);
  const [claims, setClaims] = useState<Claim[]>([]);
  const [statusFilter, setStatusFilter] = useState("");
  const [loadingClaims, setLoadingClaims] = useState(false);
  const [pageError, setPageError] = useState("");
  const [authLoading, setAuthLoading] = useState(false);
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const totalAmount = useMemo(
    () => claims.reduce((total, claim) => total + claim.claimAmount, 0),
    [claims],
  );

  const loadClaims = useCallback(async () => {
    if (!session) return;
    setLoadingClaims(true);
    setPageError("");
    try {
      setClaims(await api.claims(session.token, statusFilter));
    } catch (error) {
      setPageError(error instanceof Error ? error.message : "Could not load claims.");
    } finally {
      setLoadingClaims(false);
    }
  }, [session, statusFilter]);

  useEffect(() => {
    void loadClaims();
  }, [loadClaims]);

  async function authenticate(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const loginName = String(form.get("username") ?? "");
    const loginPassword = String(form.get("password") ?? "");
    setAuthLoading(true);
    setPageError("");
    try {
      if (authMode === "register") {
        await api.register({
          username: loginName,
          email: String(form.get("email") ?? ""),
          password: loginPassword,
        });
      }
      const nextSession = await api.login({ username: loginName, password: loginPassword });
      setSession(nextSession);
      localStorage.setItem(sessionKey, JSON.stringify(nextSession));
    } catch (error) {
      setPageError(error instanceof Error ? error.message : "Sign-in failed.");
    } finally {
      setAuthLoading(false);
    }
  }

  async function demoLogin(name: string) {
    setAuthLoading(true);
    setPageError("");
    try {
      const nextSession = await api.login({ username: name, password: "ClaimFlowDemo!2026" });
      setSession(nextSession);
      localStorage.setItem(sessionKey, JSON.stringify(nextSession));
    } catch (error) {
      setPageError(error instanceof Error ? error.message : "Demo sign-in failed.");
    } finally {
      setAuthLoading(false);
    }
  }

  function signOut() {
    localStorage.removeItem(sessionKey);
    setSession(null);
    setClaims([]);
  }

  if (!session) {
    return (
      <main className="auth-page">
        <section className="auth-card">
          <div className="brand-mark">C</div>
          <p className="eyebrow">CLAIMFLOW WORKSPACE</p>
          <h1>{authMode === "login" ? "Welcome back" : "Create your account"}</h1>
          <p className="muted">Sign in to manage claims.</p>
          <form onSubmit={authenticate} className="stack-form">
            <label>
              Username
              <input name="username" autoComplete="username" required minLength={3} value={username}
                onChange={(event) => setUsername(event.target.value)} />
            </label>
            {authMode === "register" && (
              <label>
                Email
                <input name="email" type="email" autoComplete="email" required />
              </label>
            )}
            <label>
              Password
              <input
                name="password"
                type="password"
                autoComplete={authMode === "login" ? "current-password" : "new-password"}
                minLength={10}
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
              />
            </label>
            <fieldset className="document-checklist full-width">
              <legend>Documents on hand</legend>
              {[
                ["POLICE_REPORT", "Police report"],
                ["REPAIR_ESTIMATE", "Repair estimate"],
                ["INCIDENT_PHOTOS", "Incident photos"],
                ["ITEMIZED_BILL", "Itemized bill"],
                ["MEDICAL_RECORD", "Medical record"],
                ["PROOF_OF_OWNERSHIP", "Proof of ownership"],
              ].map(([value, label]) => (
                <label key={value} className="checkbox-option">
                  <input type="checkbox" name="documentTypes" value={value} />
                  {label}
                </label>
              ))}
            </fieldset>
            {pageError && <p className="error-banner" role="alert">{pageError}</p>}
            <button className="primary-button" disabled={authLoading}>
              {authLoading ? "Please wait…" : authMode === "login" ? "Sign in" : "Create account"}
            </button>
            {authMode === "login" && (
              <div className="demo-logins">
                <span>Demo access · shared password: ClaimFlowDemo!2026</span>
                <div>
                  <button className="secondary-button" disabled={authLoading} onClick={() => void demoLogin("policyholder1")}>
                    Policyholder
                  </button>
                  <button className="secondary-button" disabled={authLoading} onClick={() => void demoLogin("adjuster1")}>
                    Adjuster
                  </button>
                </div>
              </div>
            )}
          </form>
          <button
            className="text-button"
            onClick={() => {
              setAuthMode(authMode === "login" ? "register" : "login");
              setPageError("");
            }}
          >
            {authMode === "login" ? "New here? Create an account" : "Already registered? Sign in"}
          </button>
        </section>
      </main>
    );
  }

  const isReviewer = ["ADJUSTER", "ADMIN"].includes(session.user.role);
  const submittedCount = claims.filter((claim) => claim.claimStatus === "SUBMITTED").length;
  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" aria-label="ClaimFlow home">
          <span className="brand-mark small">C</span>
          <span>claimflow</span>
        </a>
        <div className="user-menu">
          <div>
            <strong>{session.user.username}</strong>
            <span>{session.user.role.toLowerCase()}</span>
          </div>
          <button className="text-button" onClick={signOut}>Sign out</button>
        </div>
      </header>

      <main className="workspace">
        <section className="page-heading">
          <div>
            <p className="eyebrow">CLAIMS OVERVIEW</p>
            <h1>{isReviewer ? "Review claims" : "Your claims"}</h1>
            <p className="muted">Track each claim and keep the next step moving.</p>
          </div>
          <button className="secondary-button" onClick={() => void loadClaims()} disabled={loadingClaims}>
            {loadingClaims ? "Refreshing…" : "Refresh"}
          </button>
        </section>

        <section className="summary-grid" aria-label="Claim summary">
          <article className="summary-card">
            <span className="summary-label">Claims in view</span>
            <strong>{claims.length}</strong>
            <span className="summary-caption">Based on the selected status</span>
          </article>
          <article className="summary-card">
            <span className="summary-label">Awaiting review</span>
            <strong>{submittedCount}</strong>
            <span className="summary-caption">Submitted claims</span>
          </article>
          <article className="summary-card">
            <span className="summary-label">Total claimed</span>
            <strong>{formatCurrency(totalAmount)}</strong>
            <span className="summary-caption">Visible claim amounts</span>
          </article>
        </section>

        {pageError && <p className="error-banner" role="alert">{pageError}</p>}

        {!isReviewer && (
          <ClaimForm
            token={session.token}
            email={session.user.email}
            onCreated={loadClaims}
          />
        )}

        <section className="claims-panel">
          <div className="panel-heading">
            <div>
              <h2>Recent claims</h2>
              <p className="muted">Open a claim to follow its current status.</p>
            </div>
            <label className="filter-control">
              <span>Status</span>
              <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
                <option value="">All statuses</option>
                <option value="SUBMITTED">Submitted</option>
                <option value="UNDER_REVIEW">Under review</option>
                <option value="APPROVED">Approved</option>
                <option value="PARTIALLY_APPROVED">Partially approved</option>
                <option value="REJECTED">Rejected</option>
                <option value="PAID">Paid</option>
              </select>
            </label>
          </div>

          {loadingClaims ? (
            <div className="empty-state">Loading your claims…</div>
          ) : claims.length === 0 ? (
            <div className="empty-state">No claims match this status yet.</div>
          ) : (
            <div className="claim-list">
              {claims.map((claim) => (
                <ClaimCard
                  key={claim.claimId}
                  claim={claim}
                  canReview={isReviewer}
                  token={session.token}
                  onUpdated={loadClaims}
                  currentUsername={session.user.username}
                />
              ))}
            </div>
          )}
        </section>
      </main>
    </div>
  );
}

function ClaimForm({
  token,
  email,
  onCreated,
}: {
  token: string;
  email: string;
  onCreated: () => Promise<void>;
}) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [triage, setTriage] = useState<TriageResult | null>(null);

  function readForm(form: HTMLFormElement) {
    const data = new FormData(form);
    return {
      claimType: String(data.get("claimType") ?? ""),
      claimAmount: Number(data.get("claimAmount")),
      emailId: String(data.get("emailId") ?? ""),
      description: String(data.get("description") ?? ""),
      policyNumber: String(data.get("policyNumber") ?? ""),
      incidentDate: String(data.get("incidentDate") ?? ""),
      documentTypes: data.getAll("documentTypes").map(String),
    };
  }

  async function checkCompleteness(form: HTMLFormElement) {
    if (!form.reportValidity()) return;
    setBusy(true);
    setError("");
    setTriage(null);
    try {
      const { documentTypes, ...claimDetails } = readForm(form);
      setTriage(await api.triage(token, { ...claimDetails, documentTypes }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Triage is unavailable.");
    } finally {
      setBusy(false);
    }
  }

  async function submitClaim(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const formElement = event.currentTarget;
    setBusy(true);
    setError("");
    try {
      const claim = readForm(formElement);
      await api.createClaim(token, {
        claimType: claim.claimType,
        claimAmount: claim.claimAmount,
        emailId: claim.emailId,
        description: claim.description,
        policyNumber: claim.policyNumber,
        incidentDate: claim.incidentDate,
      });
      formElement.reset();
      setTriage(null);
      await onCreated();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Claim could not be submitted.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="form-panel">
      <div className="panel-heading">
        <div>
          <h2>Start a claim</h2>
          <p className="muted">Share the key details; you can track the review here.</p>
        </div>
      </div>
      <form className="claim-form" onSubmit={submitClaim}>
        <label>
          Claim type
          <select name="claimType" required defaultValue="AUTO">
            <option value="AUTO">Auto</option>
            <option value="HEALTH">Health</option>
            <option value="PROPERTY">Property</option>
          </select>
        </label>
        <label>
          Amount
          <input name="claimAmount" type="number" min="0.01" step="0.01" placeholder="0.00" required />
        </label>
        <label>
          Contact email
          <input name="emailId" type="email" defaultValue={email} required />
        </label>
        <label>
          Policy number
          <input name="policyNumber" required maxLength={40} pattern="[A-Za-z0-9-]{4,40}" />
        </label>
        <label>
          Incident date
          <input name="incidentDate" type="date" max={new Date().toISOString().slice(0, 10)} required />
        </label>
        <label className="full-width">
          What happened?
          <textarea
            name="description"
            rows={3}
            minLength={20}
            maxLength={2000}
            placeholder="Describe the incident and the loss you are reporting."
            required
          />
        </label>
        {triage && (
          <div className="triage-result full-width" role="status">
            <strong>{triage.completenessScore}% complete · {triage.priority} priority</strong>
            <span>{triage.rationale}</span>
            {triage.missingFields.length > 0 && (
              <span>Still needed: {triage.missingFields.join(", ")}</span>
            )}
          </div>
        )}
        {error && <p className="error-banner full-width" role="alert">{error}</p>}
        <div className="form-actions full-width">
          <button className="secondary-button" type="button" disabled={busy} onClick={(event) => {
            const form = event.currentTarget.form;
            if (form) void checkCompleteness(form);
          }}>
            Check completeness
          </button>
          <button className="primary-button" disabled={busy}>
            {busy ? "Submitting…" : "Submit claim"}
          </button>
        </div>
      </form>
    </section>
  );
}

function ClaimCard({
  claim,
  canReview,
  token,
  onUpdated,
  currentUsername,
}: {
  claim: Claim;
  canReview: boolean;
  token: string;
  onUpdated: () => Promise<void>;
  currentUsername: string;
}) {
  const [reviewNote, setReviewNote] = useState("");
  const [partialPayout, setPartialPayout] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [expanded, setExpanded] = useState(false);

  async function review(status: string) {
    setBusy(true);
    setError("");
    try {
      const payout = status === "PARTIALLY_APPROVED" ? Number(partialPayout) : undefined;
      await api.review(token, claim.claimId, status, reviewNote, payout);
      await onUpdated();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Could not update this claim.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <article className="claim-card">
      <div className="claim-main">
        <div className="claim-title-row">
          <div>
            <span className="claim-reference">{claim.claimReference}</span>
            <h3>{claim.claimType}</h3>
          </div>
          <span className={`status-pill status-${claim.claimStatus.toLowerCase().replaceAll("_", "-")}`}>
            {claim.claimStatus}
          </span>
        </div>
        <p className="claim-description">{claim.description}</p>
        <div className="claim-meta">
          <span>{formatCurrency(claim.claimAmount)}</span>
          <span>Incident {claim.incidentDate}</span>
          <span>Policy {claim.policyNumber}</span>
          {canReview && <span>{claim.emailId}</span>}
        </div>
        {claim.reviewNote && <p className="review-note"><strong>Review note:</strong> {claim.reviewNote}</p>}
        <button className="text-button detail-toggle" type="button" onClick={() => setExpanded(!expanded)}>
          {expanded ? "Hide details" : "Claim details & history"}
        </button>
        {expanded && <ClaimDetail token={token} claim={claim} currentUsername={currentUsername} />}
        {canReview && (
          <div className="review-controls">
            <input
              aria-label={`Review note for claim ${claim.claimId}`}
              value={reviewNote}
              onChange={(event) => setReviewNote(event.target.value)}
              placeholder="Optional note for the claimant"
              maxLength={2000}
            />
            {claim.claimStatus === "UNDER_REVIEW" && (
              <input
                type="number"
                min="0.01"
                max={Math.max(0, Math.min(
                  claim.claimAmount - claim.deductibleAmount,
                  claim.coverageLimit,
                ))}
                step="0.01"
                aria-label={`Partial payout for claim ${claim.claimId}`}
                value={partialPayout}
                onChange={(event) => setPartialPayout(event.target.value)}
                placeholder="Partial payout amount"
              />
            )}
            <div className="review-actions">
              {claim.claimStatus === "SUBMITTED" && (
                <button type="button" disabled={busy} onClick={() => void review("UNDER_REVIEW")}>Start review</button>
              )}
              {claim.claimStatus === "UNDER_REVIEW" && (
                <>
                  <button type="button" disabled={busy} onClick={() => void review("APPROVED")}>Approve</button>
                  <button type="button" disabled={busy || !partialPayout} onClick={() => void review("PARTIALLY_APPROVED")}>
                    Partial approval
                  </button>
                  <button type="button" className="reject-button" disabled={busy} onClick={() => void review("REJECTED")}>
                    Reject
                  </button>
                </>
              )}
              {["APPROVED", "PARTIALLY_APPROVED"].includes(claim.claimStatus) && (
                <button type="button" disabled={busy} onClick={() => void review("PAID")}>Mark paid</button>
              )}
            </div>
          </div>
        )}
        {error && <p className="inline-error" role="alert">{error}</p>}
      </div>
    </article>
  );
}

function ClaimDetail({
  token,
  claim,
  currentUsername,
}: {
  token: string;
  claim: Claim;
  currentUsername: string;
}) {
  const [history, setHistory] = useState<ClaimAudit[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    api.history(token, claim.claimId)
      .then((entries) => {
        if (active) setHistory(entries);
      })
      .catch((cause: unknown) => {
        if (active) setError(cause instanceof Error ? cause.message : "Could not load claim history.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [claim.claimId, token]);

  return (
    <section className="claim-detail">
      <div className="payout-breakdown">
        <div><span>Claimed</span><strong>{formatCurrency(claim.claimAmount)}</strong></div>
        <div><span>Deductible</span><strong>{formatCurrency(claim.deductibleAmount)}</strong></div>
        <div><span>Coverage cap</span><strong>{formatCurrency(claim.coverageLimit)}</strong></div>
        <div><span>Approved payout</span><strong>
          {claim.approvedPayoutAmount == null ? "—" : formatCurrency(claim.approvedPayoutAmount)}
        </strong></div>
      </div>
      <div className="audit-heading">
        <h4>Audit timeline</h4>
        {loading && <span>Loading…</span>}
      </div>
      {error && <p className="inline-error" role="alert">{error}</p>}
      {!loading && history.length === 0 && !error && <p className="muted">No history recorded.</p>}
      <ol className="audit-timeline">
        {history.map((entry, index) => (
          <li key={`${entry.timestamp}-${index}`}>
            <span className="audit-dot" />
            <div>
              <strong>{entry.fromStatus ? `${entry.fromStatus} → ${entry.toStatus}` : entry.toStatus}</strong>
              <p>{entry.remarks || "Status recorded"} · {entry.actorUsername === currentUsername ? "you" : entry.actorUsername}</p>
              <time dateTime={entry.timestamp}>{new Date(entry.timestamp).toLocaleString()}</time>
            </div>
          </li>
        ))}
      </ol>
    </section>
  );
}
