import React, { useEffect, useState } from 'react'

type Currency = { code: string; name?: string }

export default function ConversionPage() {
    const [currencies, setCurrencies] = useState<Currency[]>([])
    const [from, setFrom] = useState('USD')
    const [to, setTo] = useState('EUR')
    const [amount, setAmount] = useState<number>(1)
    const [result, setResult] = useState<number | null>(null)
    const [loading, setLoading] = useState(false)

    useEffect(() => {
        fetch('/api/v1/currencies')
            .then(r => r.json())
            .then((data: string[]) => setCurrencies(data.map(c => ({ code: c }))))
            .catch(() => setCurrencies([{ code: 'USD' }, { code: 'EUR' }]))
    }, [])

    async function convert() {
        setLoading(true)
        try {
            const res = await fetch(`/api/v1/currencies/exchange-rates?base=${encodeURIComponent(from)}&target=${encodeURIComponent(to)}`)
            const data = await res.json()
            // Expecting { rate: number } or similar; fall back to data[0]
            const rate = data.rate ?? data[0]?.rate ?? null
            if (rate != null) setResult(Number(rate) * Number(amount))
            else setResult(null)
        } catch (e) {
            setResult(null)
        } finally {
            setLoading(false)
        }
    }

    return (
        <div>
            <h2>Convert</h2>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                <input type="number" value={amount} min={0} onChange={e => setAmount(Number(e.target.value))} style={{ width: 100 }} />
                <select value={from} onChange={e => setFrom(e.target.value)}>
                    {currencies.map(c => <option key={c.code} value={c.code}>{c.code}</option>)}
                </select>
                <span>→</span>
                <select value={to} onChange={e => setTo(e.target.value)}>
                    {currencies.map(c => <option key={c.code} value={c.code}>{c.code}</option>)}
                </select>
                <button onClick={convert} disabled={loading} style={{ marginLeft: 8 }}>{loading ? 'Converting...' : 'Convert'}</button>
            </div>
            <div style={{ marginTop: 12 }}>
                {result == null ? <em>No result</em> : <strong>Result: {result.toFixed(4)}</strong>}
            </div>
        </div>
    )
}
