import React from 'react'
import ConversionPage from './pages/ConversionPage'

export default function App() {
	return (
		<div className="app-root">
			<header className="app-header">
				<h1>Currency Exchange</h1>
			</header>
			<main className="app-main">
				<ConversionPage />
			</main>
		</div>
	)
}
