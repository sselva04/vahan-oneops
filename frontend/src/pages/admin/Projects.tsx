import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../../api'
import { ErrorNote, errorText } from '../../components'
import type { Customer, ProjectSummary } from '../../types'

export default function Projects() {
  const navigate = useNavigate()
  const [projects, setProjects] = useState<ProjectSummary[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [drawingNo, setDrawingNo] = useState('')
  const [name, setName] = useState('')
  const [customers, setCustomers] = useState<Customer[]>([])
  const [customerId, setCustomerId] = useState<number | ''>('')
  const [poNumber, setPoNumber] = useState('')
  const [selected, setSelected] = useState<Set<number>>(new Set())
  const [deleting, setDeleting] = useState(false)

  const load = () => api.projects().then(setProjects).catch(e => setError(errorText(e)))
  useEffect(() => {
    load()
    api.customers(false).then(setCustomers).catch(e => setError(errorText(e)))
  }, [])

  const toggle = (id: number) => setSelected(prev => {
    const next = new Set(prev)
    if (next.has(id)) next.delete(id); else next.add(id)
    return next
  })
  const allSelected = !!projects && projects.length > 0 && projects.every(p => selected.has(p.id))

  const deleteSelected = async () => {
    const ids = [...selected]
    if (!window.confirm(`Delete ${ids.length} project(s) and ALL their parts, stages, rejections, machine-hour entries and raw material purchases? This cannot be undone.`)) return
    setDeleting(true); setError(null)
    try {
      await api.deleteProjects(ids)
      setSelected(new Set())
      await load()
    } catch (err) {
      setError(errorText(err))
    } finally {
      setDeleting(false)
    }
  }

  const create = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    try {
      const p = await api.createProject(drawingNo, name, customerId === '' ? null : customerId, poNumber.trim() || null)
      navigate(`/admin/projects/${p.id}`)
    } catch (err) {
      setError(errorText(err))
    }
  }

  return (
    <div>
      <h1>Projects</h1>
      <form className="card inline-form" onSubmit={create}>
        <h2>New project</h2>
        <div className="grid">
          <label>Project (drawing) number
            <input value={drawingNo} onChange={e => setDrawingNo(e.target.value)} placeholder="VDE-0324-08-00-00" required />
          </label>
          <label>Project name
            <input value={name} onChange={e => setName(e.target.value)} required />
          </label>
          <label>PO number (optional)
            <input value={poNumber} onChange={e => setPoNumber(e.target.value)} maxLength={60} />
          </label>
          <label>Customer
            <select value={customerId} onChange={e => setCustomerId(e.target.value ? Number(e.target.value) : '')} required>
              <option value="">— choose —</option>
              {customers.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}
            </select>
          </label>
        </div>
        <ErrorNote message={error} />
        <button className="primary">Create project</button>
      </form>

      <div className="card table-wrap">
        {selected.size > 0 && (
          <p>
            <strong>{selected.size} selected</strong>{' '}
            <button className="link danger" disabled={deleting} onClick={deleteSelected}>{deleting ? 'Deleting…' : 'Delete selected'}</button>{' '}
            <button className="link" onClick={() => setSelected(new Set())}>Clear</button>
          </p>
        )}
        <table>
          <thead>
            <tr>
              <th><input type="checkbox" checked={allSelected} aria-label="Select all"
                onChange={() => setSelected(allSelected ? new Set() : new Set((projects ?? []).map(p => p.id)))} /></th>
              <th>Order no.</th><th>Drawing no.</th><th>PO no.</th><th>Project</th><th>Customer</th><th>Parts</th><th>Progress</th><th>Not allocated</th></tr>
          </thead>
          <tbody>
            {projects?.map(p => {
              const pct = p.stageCount === 0 ? 0 : Math.round((p.stagesDone / p.stageCount) * 100)
              return (
                <tr key={p.id}>
                  <td><input type="checkbox" checked={selected.has(p.id)} onChange={() => toggle(p.id)} aria-label={`Select ${p.drawingNo}`} /></td>
                  <td>{p.orderNumber ?? <span className="muted">—</span>}</td>
                  <td><Link to={`/admin/projects/${p.id}`}><strong>{p.drawingNo}</strong></Link></td>
                  <td>{p.poNumber ?? <span className="muted">—</span>}</td>
                  <td>{p.name}</td>
                  <td>{p.customerName ?? <span className="muted">—</span>}</td>
                  <td>{p.partCount}</td>
                  <td>
                    <div className="bar"><div style={{ width: `${pct}%` }} /></div>
                    <span className="muted small">{p.stagesDone}/{p.stageCount} stages</span>
                  </td>
                  <td>{p.stagesUnassigned > 0 ? <span className="badge warn">{p.stagesUnassigned}</span> : '—'}</td>
                </tr>
              )
            })}
            {projects?.length === 0 && <tr><td colSpan={9} className="empty">No projects yet. Create the first one above.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  )
}
