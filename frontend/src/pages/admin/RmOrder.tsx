import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../../api'
import { SHAPE_LABEL, sizeText } from '../../weight'
import type { ProjectDetail, Supplier } from '../../types'

/** A printable raw-material order for one project. Use Print → "Save as PDF" in the browser. */
export default function RmOrder() {
  const { id } = useParams()
  const [project, setProject] = useState<ProjectDetail | null>(null)
  const [suppliers, setSuppliers] = useState<Supplier[]>([])
  const [supplierId, setSupplierId] = useState<number | ''>('')
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.project(Number(id)).then(setProject).catch(e => setError(e instanceof Error ? e.message : 'Could not load'))
    api.suppliers(false).then(setSuppliers).catch(() => {})
  }, [id])

  if (error) return <p className="error">{error}</p>
  if (!project) return <p>Loading…</p>

  const supplier = suppliers.find(s => s.id === supplierId)
  const rows = project.parts.filter(p => p.rawMaterial)
  const total = rows.reduce((sum, p) => sum + (p.rawMaterial?.theoreticalTotalKg ?? 0), 0)
  const today = new Date().toLocaleDateString('en-IN')

  return (
    <div className="rm-order">
      <style>{`@media print { .no-print { display: none !important; } nav, header, aside { display: none !important; } }
        .rm-order table { width: 100%; border-collapse: collapse; }
        .rm-order th, .rm-order td { border: 1px solid #999; padding: 4px 8px; text-align: left; }`}</style>
      <div className="no-print">
        <p><Link to={`/admin/projects/${project.id}`}>← Back to project</Link></p>
        <label>Supplier{' '}
          <select value={supplierId} onChange={e => setSupplierId(e.target.value === '' ? '' : Number(e.target.value))}>
            <option value="">— choose —</option>
            {suppliers.map(s => <option key={s.id} value={s.id}>{s.name}</option>)}
          </select>
        </label>{' '}
        <button className="primary" onClick={() => window.print()}>Print / Save as PDF</button>
      </div>
      <h1>Raw Material Order</h1>
      <p>
        Order no.: <strong>{project.orderNumber ?? '—'}</strong> &nbsp; PO no.: <strong>{project.poNumber ?? '—'}</strong> &nbsp; Date: {today}
      </p>
      <p>Project: {project.drawingNo} — {project.name}{project.customerName ? ` (${project.customerName})` : ''}</p>
      <p>To: <strong>{supplier?.name ?? '—'}</strong>{supplier?.address ? `, ${supplier.address}` : ''}</p>
      <table>
        <thead>
          <tr><th>#</th><th>Part</th><th>Material</th><th>Shape</th><th>Size (mm)</th><th>Qty</th><th>Weight / piece (kg)</th><th>Total weight (kg)</th></tr>
        </thead>
        <tbody>
          {rows.length === 0 && <tr><td colSpan={8}>No raw material has been entered for this project's parts.</td></tr>}
          {rows.map((p, i) => {
            const m = p.rawMaterial!
            return (
              <tr key={p.id}>
                <td>{i + 1}</td>
                <td>{p.drawingNo} {p.name}</td>
                <td>{m.materialName}</td>
                <td>{SHAPE_LABEL[m.shape]}</td>
                <td>{sizeText(m.shape, m.dimA, m.dimB, m.dimC, m.manualWeightKg)}</td>
                <td>{p.quantity}</td>
                <td>{m.theoreticalPerPieceKg.toFixed(2)}</td>
                <td>{m.theoreticalTotalKg.toFixed(2)}</td>
              </tr>
            )
          })}
        </tbody>
        {rows.length > 0 && <tfoot><tr><td colSpan={7}><strong>Total</strong></td><td><strong>{total.toFixed(2)}</strong></td></tr></tfoot>}
      </table>
    </div>
  )
}
