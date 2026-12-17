import { StrictMode, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import './style.css'

type MoneyPair = { rounded: number; truncated: number }
type LineItem = MoneyPair & { accountId: string }
type BillingResult = { returnCode: number; lineItems: LineItem[]; totals: MoneyPair | null }
type ParityStatus = { suite: string; passed: number; failed: number; scope: string }
type Operation = 'rate' | 'close'

const sample = 'A001+0001\nA002+0002\nA003-0003\nA004+0005'
const money = new Intl.NumberFormat('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })

function parseUsage(text: string) {
  return text.split(/\r?\n/).flatMap((line, index) => {
    if (line === '') return []
    const match = /^([ -~]{4})([+-][0-9]{4})$/.exec(line)
    if (!match) throw new Error('Line ' + (index + 1) + ': enter a four-character account followed by signed four-digit kWh (e.g. A001+0001).')
    return [{ accountId: match[1], kwh: Number(match[2]) }]
  })
}

function App() {
  const [input, setInput] = useState(sample)
  const [parity, setParity] = useState<ParityStatus>()
  const [parityFailed, setParityFailed] = useState(false)
  const [pending, setPending] = useState<Operation>()
  const [completed, setCompleted] = useState<Operation>()
  const [result, setResult] = useState<BillingResult>()
  const [error, setError] = useState<string>()

  useEffect(() => {
    const controller = new AbortController()
    fetch('/api/billing/parity', { signal: controller.signal })
      .then((response) => {
        if (!response.ok) throw new Error('Verification status unavailable')
        return response.json() as Promise<ParityStatus>
      })
      .then(setParity)
      .catch(() => {
        if (!controller.signal.aborted) setParityFailed(true)
      })
    return () => controller.abort()
  }, [])

  async function run(operation: Operation) {
    setPending(operation)
    setResult(undefined)
    setCompleted(undefined)
    setError(undefined)
    try {
      const usage = parseUsage(input)
      const response = await fetch('/api/billing/' + operation, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ usage }),
      })
      if (!response.ok) throw new Error('Billing API returned HTTP ' + response.status + '.')
      setResult(await response.json() as BillingResult)
      setCompleted(operation)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'The billing request failed.')
    } finally {
      setPending(undefined)
    }
  }

  return (
    <>
      <header className="masthead">
        <div className="shell">
          <div className="eyebrow">METER OPERATIONS</div>
          <h1>Utility Billing Console</h1>
          <p>Rate monthly usage and reconcile the cycle’s net charges.</p>
        </div>
      </header>

      <main className="shell">
        <section className="verification" aria-label="Differential verification" aria-live="polite">
          <div>
            <div className="eyebrow">REPLACEMENT VERIFICATION</div>
            <strong>{parity?.suite ?? 'Parity Pass Differential Test Suite'}</strong>
            <p>{parity?.scope ?? 'Committed public differential evidence'}</p>
          </div>
          <span className={parity?.failed === 0 ? 'badge verified' : 'badge'}>
            {parity ? parity.passed + '/' + (parity.passed + parity.failed) + ' passed · ' + parity.failed + ' failed'
              : parityFailed ? 'Status unavailable' : 'Loading status…'}
          </span>
        </section>

        <div className="workspace">
          <section className="panel">
            <div className="eyebrow">01 / INPUT</div>
            <h2>Meter usage</h2>
            <form onSubmit={(event) => { event.preventDefault(); void run('close') }}>
              <label htmlFor="usage">Fixed-width usage records</label>
              <p id="format">One account per line: four account characters, then signed four-digit kWh. Leave blank to run an empty cycle.</p>
              <textarea id="usage" aria-describedby="format" spellCheck={false} rows={8}
                value={input} onChange={(event) => setInput(event.target.value)} />
              <div className="actions">
                <button type="submit" disabled={pending !== undefined}>
                  {pending === 'close' ? 'Closing…' : 'Run billing close'}
                </button>
                <button className="secondary" type="button" disabled={pending !== undefined} onClick={() => void run('rate')}>
                  {pending === 'rate' ? 'Rating…' : 'Calculate rates'}
                </button>
              </div>
            </form>
            {error && <p className="error" role="alert">{error}</p>}
          </section>

          <section className="panel" aria-label="Run output" aria-busy={pending !== undefined}>
            <div className="eyebrow">02 / OUTPUT</div>
            <h2>Billing results</h2>
            <div aria-live="polite">
              {result ? (
                <>
                  <div className="run-meta">
                    <span>{completed === 'close' ? 'BLRATE → BLCLOSE' : 'BLRATE'}</span>
                    <span className="badge">Return code {result.returnCode}</span>
                  </div>
                  <div className="totals">
                    <div><span>Net rounded</span><strong>{result.totals ? money.format(result.totals.rounded) : '—'}</strong></div>
                    <div><span>Net truncated</span><strong>{result.totals ? money.format(result.totals.truncated) : '—'}</strong></div>
                  </div>
                  {!result.totals && <p>Run billing close to calculate net totals.</p>}
                  <div className="table-wrap">
                    <table>
                      <caption>Account line items</caption>
                      <thead><tr><th scope="col">Account</th><th scope="col">Rounded</th><th scope="col">Truncated</th></tr></thead>
                      <tbody>
                        {result.lineItems.map((item, i) => (
                          <tr key={i}><th scope="row">{item.accountId}</th><td>{money.format(item.rounded)}</td><td>{money.format(item.truncated)}</td></tr>
                        ))}
                        {result.lineItems.length === 0 && <tr><td colSpan={3}>No account line items.</td></tr>}
                      </tbody>
                    </table>
                  </div>
                </>
              ) : <p>{pending ? 'Waiting for the billing API…' : 'Run a rate calculation or billing close to inspect line items and return codes.'}</p>}
            </div>
          </section>
        </div>
      </main>
    </>
  )
}

createRoot(document.getElementById('root')!).render(<StrictMode><App /></StrictMode>)
