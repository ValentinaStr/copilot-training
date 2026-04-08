export async function fetchCurrencies(): Promise<string[]> {
    const res = await fetch('/api/v1/currencies')
    if (!res.ok) throw new Error('Failed to load currencies')
    return res.json()
}

export async function fetchRate(base: string, target: string): Promise<number> {
    const res = await fetch(`/api/v1/currencies/exchange-rates?base=${encodeURIComponent(base)}&target=${encodeURIComponent(target)}`)
    if (!res.ok) throw new Error('Failed to load rate')
    const data = await res.json()
    return data.rate ?? data[0]?.rate
}
