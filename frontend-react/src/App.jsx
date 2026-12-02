import React, { useState, useEffect } from 'react';

const API_BASE = (import.meta.env.VITE_API_GATEWAY_URL || '').replace(/\/$/, '');
const EUREKA_URL = import.meta.env.VITE_EUREKA_URL || 'http://localhost:8761';
const PROMETHEUS_URL = import.meta.env.VITE_PROMETHEUS_URL || 'http://localhost:9090';
const GRAFANA_URL = import.meta.env.VITE_GRAFANA_URL || 'http://localhost:3000';

const ESTADOS = [
  { key: 'RECIBIDO', label: 'Recibido', color: '#0284c7' },
  { key: 'EN_REPARACION', label: 'En Reparación', color: '#d97706' },
  { key: 'LISTO', label: 'Listo', color: '#4f46e5' },
  { key: 'ENTREGADO', label: 'Entregado', color: '#059669' },
];

export default function App() {
  const [activeView, setActiveView] = useState('dashboard');
  const [modoOrdenes, setModoOrdenes] = useState('tabla'); // 'tabla' | 'kanban'

  // Datos cargados desde los microservicios
  const [clientes, setClientes] = useState([]);
  const [equipos, setEquipos] = useState([]);
  const [ordenes, setOrdenes] = useState([]);

  // Filtros
  const [filtroEstado, setFiltroEstado] = useState('TODOS');
  const [busqueda, setBusqueda] = useState('');

  // Modales
  const [modalOrden, setModalOrden] = useState(false);
  const [modalEquipo, setModalEquipo] = useState(false);
  const [modalCliente, setModalCliente] = useState(false);

  // Formularios
  const [clienteForm, setClienteForm] = useState({
    nombres: '',
    apellidos: '',
    telefono: '',
    email: '',
  });
  const [editingClienteId, setEditingClienteId] = useState(null);

  const [equipoForm, setEquipoForm] = useState({
    codigo: '',
    tipo: 'Laptop',
    marca: '',
    modelo: '',
    idCliente: '',
  });
  const [editingEquipoId, setEditingEquipoId] = useState(null);

  const [ordenForm, setOrdenForm] = useState({
    idEquipo: '',
    fechaIngreso: new Date().toISOString().slice(0, 19),
    descripcion: '',
    costoEstimado: '150.00',
  });

  // Notificación Toast
  const [toast, setToast] = useState(null);
  const [healthMap, setHealthMap] = useState({});
  const [cbMap, setCbMap] = useState({});
  const [feignTestResult, setFeignTestResult] = useState(null);
  const [loadingMonitor, setLoadingMonitor] = useState(false);

  function showToast(mensaje, ok = true) {
    setToast({ mensaje, ok });
    setTimeout(() => setToast(null), 3800);
  }

  async function callApi(method, url, body = null) {
    const opts = {
      method,
      headers: { 'Content-Type': 'application/json' },
    };
    if (body !== null) opts.body = JSON.stringify(body);
    const res = await fetch(`${API_BASE}${url}`, opts);
    const text = await res.text();
    let data = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = null;
    }
    return { ok: res.ok, status: res.status, data };
  }

  async function cargarDatos() {
    try {
      const [rC, rE, rO] = await Promise.all([
        callApi('GET', '/api/clientes'),
        callApi('GET', '/api/equipos'),
        callApi('GET', '/api/ordenes'),
      ]);
      if (rC.ok && Array.isArray(rC.data)) setClientes(rC.data);
      if (rE.ok && Array.isArray(rE.data)) setEquipos(rE.data);
      if (rO.ok && Array.isArray(rO.data)) setOrdenes(rO.data);
    } catch {
      showToast('Error de conexión con el servidor de microservicios', false);
    }
  }

  async function cargarMonitoreo() {
    setLoadingMonitor(true);
    try {
      const [hGw, hCli, hEq, hOrd, cbEq, cbOrd] = await Promise.all([
        callApi('GET', '/actuator/health').catch(() => ({ ok: false })),
        callApi('GET', '/monitor/clientes/health').catch(() => ({ ok: false })),
        callApi('GET', '/monitor/equipos/health').catch(() => ({ ok: false })),
        callApi('GET', '/monitor/ordenes/health').catch(() => ({ ok: false })),
        callApi('GET', '/monitor/equipos/circuitbreakers').catch(() => ({ ok: false })),
        callApi('GET', '/monitor/ordenes/circuitbreakers').catch(() => ({ ok: false })),
      ]);
      setHealthMap({
        gateway: hGw.data?.status || (hGw.ok ? 'UP' : 'DOWN'),
        cliente: hCli.data?.status || (hCli.ok ? 'UP' : 'DOWN'),
        equipo: hEq.data?.status || (hEq.ok ? 'UP' : 'DOWN'),
        orden: hOrd.data?.status || (hOrd.ok ? 'UP' : 'DOWN'),
      });
      setCbMap({
        clienteServiceCB: cbEq.data?.circuitBreakers?.clienteServiceCB || null,
        equipoServiceCB: cbOrd.data?.circuitBreakers?.equipoServiceCB || null,
      });
    } finally {
      setLoadingMonitor(false);
    }
  }

  async function probarOpenFeign(ruta, etiqueta) {
    const res = await callApi('GET', ruta);
    setFeignTestResult({
      etiqueta,
      ruta: `${API_BASE || 'http://localhost:8080'}${ruta}`,
      status: res.status,
      fallbackActivo: Boolean(res.data?.fallbackActivo),
      data: res.data,
    });
    await cargarMonitoreo();
  }

  useEffect(() => {
    cargarDatos();
    cargarMonitoreo();
  }, []);

  function getEquipo(idEquipo) {
    return equipos.find((e) => e.id === Number(idEquipo));
  }

  function getCliente(idCliente) {
    return clientes.find((c) => c.id === Number(idCliente));
  }

  // ==================== CRUD Clientes ====================
  async function handleGuardarCliente(e) {
    e.preventDefault();
    const url = editingClienteId ? `/api/clientes/${editingClienteId}` : '/api/clientes';
    const method = editingClienteId ? 'PUT' : 'POST';
    const res = await callApi(method, url, clienteForm);

    if (res.ok) {
      showToast(editingClienteId ? 'Cliente actualizado' : 'Cliente registrado exitosamente');
      setModalCliente(false);
      setEditingClienteId(null);
      setClienteForm({ nombres: '', apellidos: '', telefono: '', email: '' });
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'Datos inválidos en el formulario de cliente', false);
    }
  }

  async function handleEliminarCliente(id) {
    const res = await callApi('DELETE', `/api/clientes/${id}`);
    if (res.ok) {
      showToast('Cliente eliminado del sistema');
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'No se pudo eliminar el cliente', false);
    }
  }

  // ==================== CRUD Equipos ====================
  async function handleGuardarEquipo(e) {
    e.preventDefault();
    const payload = {
      ...equipoForm,
      idCliente: Number(equipoForm.idCliente),
    };
    const url = editingEquipoId ? `/api/equipos/${editingEquipoId}` : '/api/equipos';
    const method = editingEquipoId ? 'PUT' : 'POST';
    const res = await callApi(method, url, payload);

    if (res.ok) {
      showToast(editingEquipoId ? 'Equipo actualizado' : 'Equipo registrado exitosamente');
      setModalEquipo(false);
      setEditingEquipoId(null);
      setEquipoForm({ codigo: '', tipo: 'Laptop', marca: '', modelo: '', idCliente: '' });
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'Error al guardar el equipo', false);
    }
  }

  async function handleEliminarEquipo(id) {
    const res = await callApi('DELETE', `/api/equipos/${id}`);
    if (res.ok) {
      showToast('Equipo eliminado');
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'No se pudo eliminar el equipo', false);
    }
  }

  // ==================== Órdenes y Cambio de Estado ====================
  async function handleCrearOrden(e) {
    e.preventDefault();
    const payload = {
      idEquipo: Number(ordenForm.idEquipo),
      fechaIngreso: ordenForm.fechaIngreso || new Date().toISOString().slice(0, 19),
      descripcion: ordenForm.descripcion,
      costoEstimado: Number(ordenForm.costoEstimado),
    };
    const res = await callApi('POST', '/api/ordenes', payload);

    if (res.ok) {
      showToast(`Orden #${res.data.id} creada con estado RECIBIDO`);
      setModalOrden(false);
      setOrdenForm({
        idEquipo: '',
        fechaIngreso: new Date().toISOString().slice(0, 19),
        descripcion: '',
        costoEstimado: '150.00',
      });
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'Error al registrar la orden', false);
    }
  }

  async function handleCambiarEstado(idOrden, nuevoEstado) {
    const res = await callApi('PUT', `/api/ordenes/${idOrden}/estado`, { estado: nuevoEstado });
    if (res.ok) {
      showToast(`Orden #${idOrden} actualizada a ${nuevoEstado}`);
      await cargarDatos();
    } else {
      showToast(res.data?.message || 'No se pudo cambiar el estado', false);
    }
  }

  async function handleEliminarOrden(id) {
    const res = await callApi('DELETE', `/api/ordenes/${id}`);
    if (res.ok) {
      showToast(`Orden #${id} eliminada`);
      await cargarDatos();
    }
  }

  // Métricas del panel
  const ordenesEnTaller = ordenes.filter((o) => o.estado !== 'ENTREGADO').length;
  const presupuestoTotal = ordenes.reduce((acc, o) => acc + Number(o.costoEstimado || 0), 0);

  // Filtro de órdenes
  const ordenesFiltradas = ordenes.filter((o) => {
    const eq = getEquipo(o.idEquipo);
    const cli = eq ? getCliente(eq.idCliente) : null;
    const pasaEstado = filtroEstado === 'TODOS' || o.estado === filtroEstado;
    const texto = `${o.id} ${o.descripcion} ${eq?.codigo || ''} ${eq?.marca || ''} ${eq?.modelo || ''} ${cli?.nombres || ''} ${cli?.apellidos || ''}`.toLowerCase();
    const pasaBusqueda = !busqueda.trim() || texto.includes(busqueda.toLowerCase());
    return pasaEstado && pasaBusqueda;
  });

  return (
    <div className="admin-shell">
      {toast && (
        <div className={`toast-alert ${toast.ok ? 'toast-ok' : 'toast-err'}`}>
          {toast.mensaje}
        </div>
      )}

      {/* ==================== SIDEBAR ADMINISTRATIVO ==================== */}
      <aside className="admin-sidebar">
        <div>
          <div className="sidebar-brand">
            <div className="sidebar-logo">
              <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.3">
                <path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z" />
              </svg>
            </div>
            <div>
              <div className="sidebar-brand-title">TechAdmin ERP</div>
              <div className="sidebar-brand-sub">Mantenimiento de Equipos</div>
            </div>
          </div>

          <div className="sidebar-section-label">Módulos Principales</div>
          <nav className="sidebar-nav">
            <button
              className={`sidebar-item ${activeView === 'dashboard' ? 'active' : ''}`}
              onClick={() => setActiveView('dashboard')}
            >
              <span className="sidebar-item-left">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <rect x="3" y="3" width="7" height="9" rx="1" />
                  <rect x="14" y="3" width="7" height="5" rx="1" />
                  <rect x="14" y="12" width="7" height="9" rx="1" />
                  <rect x="3" y="16" width="7" height="5" rx="1" />
                </svg>
                Dashboard General
              </span>
            </button>

            <button
              className={`sidebar-item ${activeView === 'ordenes' ? 'active' : ''}`}
              onClick={() => setActiveView('ordenes')}
            >
              <span className="sidebar-item-left">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <path d="M9 11l3 3L22 4" />
                  <path d="M21 12v7a2 2 0 01-2 2H5a2 2 0 01-2-2V5a2 2 0 012-2h11" />
                </svg>
                Órdenes de Servicio
              </span>
              <span className="sidebar-badge">{ordenes.length}</span>
            </button>

            <button
              className={`sidebar-item ${activeView === 'equipos' ? 'active' : ''}`}
              onClick={() => setActiveView('equipos')}
            >
              <span className="sidebar-item-left">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <rect x="2" y="3" width="20" height="14" rx="2" />
                  <path d="M8 21h8M12 17v4" />
                </svg>
                Inventario de Equipos
              </span>
              <span className="sidebar-badge">{equipos.length}</span>
            </button>

            <button
              className={`sidebar-item ${activeView === 'clientes' ? 'active' : ''}`}
              onClick={() => setActiveView('clientes')}
            >
              <span className="sidebar-item-left">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2" />
                  <circle cx="9" cy="7" r="4" />
                  <path d="M23 21v-2a4 4 0 00-3-3.87M16 3.13a4 4 0 010 7.75" />
                </svg>
                Directorio de Clientes
              </span>
              <span className="sidebar-badge">{clientes.length}</span>
            </button>

            <button
              className={`sidebar-item ${activeView === 'monitoreo' ? 'active' : ''}`}
              onClick={() => {
                setActiveView('monitoreo');
                cargarMonitoreo();
              }}
            >
              <span className="sidebar-item-left">
                <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                  <polyline points="22 12 18 12 15 21 9 3 6 12 2 12" />
                </svg>
                Resiliencia &amp; Monitoreo
              </span>
            </button>
          </nav>
        </div>

        <div className="sidebar-footer">
          <div className="admin-avatar">IH</div>
          <div>
            <div className="admin-user-name">Israel Huaman</div>
            <div className="admin-user-role">Administrador del Sistema</div>
          </div>
        </div>
      </aside>

      {/* ==================== CONTENIDO PRINCIPAL ==================== */}
      <div className="admin-main">
        <header className="admin-topbar">
          <div className="topbar-left">
            {activeView === 'dashboard' && (
              <>
                <h1>Panel de Control Administrativo</h1>
                <p>Resumen operativo de clientes, recepción de equipos y órdenes de servicio</p>
              </>
            )}
            {activeView === 'ordenes' && (
              <>
                <h1>Administración de Órdenes de Servicio</h1>
                <p>Control de estados: Recibido, En Reparación, Listo y Entregado</p>
              </>
            )}
            {activeView === 'equipos' && (
              <>
                <h1>Inventario de Equipos Registrados</h1>
                <p>Catálogo de unidades asignadas a clientes del centro técnico</p>
              </>
            )}
            {activeView === 'clientes' && (
              <>
                <h1>Directorio Maestro de Clientes</h1>
                <p>Gestión de clientes propietarios e historial de equipos</p>
              </>
            )}
            {activeView === 'monitoreo' && (
              <>
                <h1>Observabilidad, OpenFeign y Resilience4j</h1>
                <p>Telemetría Spring Boot Actuator, Circuit Breakers, Prometheus y Grafana</p>
              </>
            )}
          </div>

          <div className="topbar-right">
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => {
                setEditingClienteId(null);
                setClienteForm({ nombres: '', apellidos: '', telefono: '', email: '' });
                setModalCliente(true);
              }}
            >
              + Nuevo Cliente
            </button>
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => {
                setEditingEquipoId(null);
                setEquipoForm({
                  codigo: `EQ-00${equipos.length + 1}`,
                  tipo: 'Laptop',
                  marca: '',
                  modelo: '',
                  idCliente: clientes[0]?.id ? String(clientes[0].id) : '',
                });
                setModalEquipo(true);
              }}
            >
              + Ingresar Equipo
            </button>
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                setOrdenForm({
                  idEquipo: equipos[0]?.id ? String(equipos[0].id) : '',
                  fechaIngreso: new Date().toISOString().slice(0, 19),
                  descripcion: '',
                  costoEstimado: '150.00',
                });
                setModalOrden(true);
              }}
            >
              + Nueva Orden
            </button>
          </div>
        </header>

        <main className="admin-content">
          {/* ==================== VISTA 1: DASHBOARD GENERAL ==================== */}
          {activeView === 'dashboard' && (
            <>
              <div className="kpi-row">
                <div className="kpi-box">
                  <div className="kpi-info">
                    <span>Clientes Activos</span>
                    <h3>{clientes.length}</h3>
                    <p>Registrados en bd_cliente</p>
                  </div>
                  <div className="kpi-icon blue">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                      <path d="M16 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2" />
                      <circle cx="8.5" cy="7" r="4" />
                    </svg>
                  </div>
                </div>

                <div className="kpi-box">
                  <div className="kpi-info">
                    <span>Equipos Registrados</span>
                    <h3>{equipos.length}</h3>
                    <p>Registrados en bd_equipo</p>
                  </div>
                  <div className="kpi-icon indigo">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                      <rect x="2" y="3" width="20" height="14" rx="2" />
                      <path d="M8 21h8M12 17v4" />
                    </svg>
                  </div>
                </div>

                <div className="kpi-box">
                  <div className="kpi-info">
                    <span>Órdenes en Taller</span>
                    <h3>{ordenesEnTaller}</h3>
                    <p>De {ordenes.length} órdenes totales</p>
                  </div>
                  <div className="kpi-icon amber">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                      <circle cx="12" cy="12" r="10" />
                      <polyline points="12 6 12 12 16 14" />
                    </svg>
                  </div>
                </div>

                <div className="kpi-box">
                  <div className="kpi-info">
                    <span>Monto Estimado</span>
                    <h3>S/ {presupuestoTotal.toFixed(2)}</h3>
                    <p>Acumulado en órdenes</p>
                  </div>
                  <div className="kpi-icon emerald">
                    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2">
                      <line x1="12" y1="1" x2="12" y2="23" />
                      <path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6" />
                    </svg>
                  </div>
                </div>
              </div>

              <div className="dashboard-grid">
                <div className="panel-card">
                  <div className="panel-header">
                    <div>
                      <h2>Órdenes de Servicio Recientes</h2>
                      <p>Actualiza el estado directamente desde la fila correspondiente</p>
                    </div>
                    <button
                      type="button"
                      className="btn btn-outline btn-xs"
                      onClick={() => setActiveView('ordenes')}
                    >
                      Ver módulo completo →
                    </button>
                  </div>

                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>N.º Orden</th>
                        <th>Equipo y Cliente</th>
                        <th>Diagnóstico</th>
                        <th>Costo</th>
                        <th>Estado</th>
                        <th>Cambiar Estado</th>
                      </tr>
                    </thead>
                    <tbody>
                      {ordenes.slice(0, 6).map((o) => {
                        const eq = getEquipo(o.idEquipo);
                        const cli = eq ? getCliente(eq.idCliente) : null;
                        return (
                          <tr key={o.id}>
                            <td>
                              <span className="code-tag">ORD-{String(o.id).padStart(3, '0')}</span>
                            </td>
                            <td>
                              <div style={{ fontWeight: 700 }}>
                                {eq ? `${eq.codigo} — ${eq.marca} ${eq.modelo}` : `Equipo #${o.idEquipo}`}
                              </div>
                              <div style={{ fontSize: '0.76rem', color: '#64748b' }}>
                                {cli ? `${cli.nombres} ${cli.apellidos}` : `Cliente Registrado`}
                              </div>
                            </td>
                            <td>{o.descripcion}</td>
                            <td>
                              <strong>S/ {Number(o.costoEstimado).toFixed(2)}</strong>
                            </td>
                            <td>
                              <span className={`status-badge badge-${o.estado}`}>{o.estado}</span>
                            </td>
                            <td>
                              <div className="state-Segment">
                                {ESTADOS.map((st) => (
                                  <button
                                    key={st.key}
                                    type="button"
                                    className={`seg-btn ${o.estado === st.key ? 'active' : ''}`}
                                    onClick={() => handleCambiarEstado(o.id, st.key)}
                                  >
                                    {st.label}
                                  </button>
                                ))}
                              </div>
                            </td>
                          </tr>
                        );
                      })}
                      {ordenes.length === 0 && (
                        <tr>
                          <td colSpan="6" style={{ textAlign: 'center', color: '#64748b' }}>
                            No hay órdenes registradas. Usa el botón &quot;+ Nueva Orden&quot;.
                          </td>
                        </tr>
                      )}
                    </tbody>
                  </table>
                </div>

                {/* Columna lateral de Resumen por Estado */}
                <div className="panel-card">
                  <div className="panel-header">
                    <div>
                      <h2>Distribución por Estado</h2>
                      <p>Flujo operativo de órdenes</p>
                    </div>
                  </div>
                  <div className="panel-body">
                    {ESTADOS.map((st) => {
                      const count = ordenes.filter((o) => o.estado === st.key).length;
                      const pct = ordenes.length > 0 ? Math.round((count / ordenes.length) * 100) : 0;
                      return (
                        <div key={st.key} style={{ marginBottom: '16px' }}>
                          <div
                            style={{
                              display: 'flex',
                              justifyContent: 'space-between',
                              fontSize: '0.82rem',
                              fontWeight: 700,
                              marginBottom: '6px',
                            }}
                          >
                            <span>{st.label}</span>
                            <span>
                              {count} ({pct}%)
                            </span>
                          </div>
                          <div
                            style={{
                              height: '8px',
                              background: '#e2e8f0',
                              borderRadius: '999px',
                              overflow: 'hidden',
                            }}
                          >
                            <div
                              style={{
                                width: `${pct}%`,
                                height: '100%',
                                background: st.color,
                                borderRadius: '999px',
                              }}
                            />
                          </div>
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            </>
          )}

          {/* ==================== VISTA 2: ÓRDENES DE SERVICIO ==================== */}
          {activeView === 'ordenes' && (
            <div className="panel-card">
              <div className="panel-header">
                <div>
                  <h2>Gestión de Órdenes de Servicio</h2>
                  <p>Administra las órdenes en vista de tabla o en tablero Kanban por etapas</p>
                </div>
                <div style={{ display: 'flex', gap: '8px' }}>
                  <div className="state-Segment">
                    <button
                      type="button"
                      className={`seg-btn ${modoOrdenes === 'tabla' ? 'active' : ''}`}
                      onClick={() => setModoOrdenes('tabla')}
                    >
                      Vista Tabla
                    </button>
                    <button
                      type="button"
                      className={`seg-btn ${modoOrdenes === 'kanban' ? 'active' : ''}`}
                      onClick={() => setModoOrdenes('kanban')}
                    >
                      Tablero Kanban
                    </button>
                  </div>
                  <button
                    type="button"
                    className="btn btn-primary btn-xs"
                    onClick={() => setModalOrden(true)}
                  >
                    + Crear Orden
                  </button>
                </div>
              </div>

              {modoOrdenes === 'tabla' ? (
                <>
                  <div className="table-toolbar">
                    <div className="filter-tabs">
                      {['TODOS', 'RECIBIDO', 'EN_REPARACION', 'LISTO', 'ENTREGADO'].map((st) => (
                        <button
                          key={st}
                          type="button"
                          className={`filter-tab ${filtroEstado === st ? 'active' : ''}`}
                          onClick={() => setFiltroEstado(st)}
                        >
                          {st === 'TODOS' ? 'Todos' : st.replace('_', ' ')}
                        </button>
                      ))}
                    </div>
                    <input
                      type="text"
                      className="admin-search"
                      placeholder="Buscar por código, cliente o descripción..."
                      value={busqueda}
                      onChange={(e) => setBusqueda(e.target.value)}
                    />
                  </div>

                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>ID Orden</th>
                        <th>Equipo</th>
                        <th>Cliente</th>
                        <th>Fecha Ingreso</th>
                        <th>Descripción del Servicio</th>
                        <th>Costo</th>
                        <th>Estado Actual</th>
                        <th>Cambiar Estado</th>
                        <th>Acciones</th>
                      </tr>
                    </thead>
                    <tbody>
                      {ordenesFiltradas.map((o) => {
                        const eq = getEquipo(o.idEquipo);
                        const cli = eq ? getCliente(eq.idCliente) : null;
                        return (
                          <tr key={o.id}>
                            <td>
                              <span className="code-tag">ORD-{String(o.id).padStart(3, '0')}</span>
                            </td>
                            <td>
                              {eq ? (
                                <>
                                  <div style={{ fontWeight: 700 }}>{eq.codigo}</div>
                                  <div style={{ fontSize: '0.76rem', color: '#64748b' }}>
                                    {eq.tipo} {eq.marca} {eq.modelo}
                                  </div>
                                </>
                              ) : (
                                `Equipo #${o.idEquipo}`
                              )}
                            </td>
                            <td>
                              {cli ? `${cli.nombres} ${cli.apellidos}` : '—'}
                            </td>
                            <td>{String(o.fechaIngreso).replace('T', ' ').slice(0, 16)}</td>
                            <td>{o.descripcion}</td>
                            <td>
                              <strong>S/ {Number(o.costoEstimado).toFixed(2)}</strong>
                            </td>
                            <td>
                              <span className={`status-badge badge-${o.estado}`}>{o.estado}</span>
                            </td>
                            <td>
                              <div className="state-Segment">
                                {ESTADOS.map((st) => (
                                  <button
                                    key={st.key}
                                    type="button"
                                    className={`seg-btn ${o.estado === st.key ? 'active' : ''}`}
                                    onClick={() => handleCambiarEstado(o.id, st.key)}
                                  >
                                    {st.label}
                                  </button>
                                ))}
                              </div>
                            </td>
                            <td>
                              <button
                                type="button"
                                className="btn btn-danger btn-xs"
                                onClick={() => handleEliminarOrden(o.id)}
                              >
                                Eliminar
                              </button>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </>
              ) : (
                <div className="panel-body">
                  <div className="kanban-board">
                    {ESTADOS.map((columna) => {
                      const ordenesCol = ordenes.filter((o) => o.estado === columna.key);
                      return (
                        <div className="kanban-col" key={columna.key}>
                          <div className="kanban-col-header">
                            <span style={{ color: columna.color }}>{columna.label}</span>
                            <span className="code-tag">{ordenesCol.length}</span>
                          </div>
                          {ordenesCol.map((o) => {
                            const eq = getEquipo(o.idEquipo);
                            const cli = eq ? getCliente(eq.idCliente) : null;
                            return (
                              <div className="kanban-card" key={o.id}>
                                <div className="kanban-card-top">
                                  <span className="code-tag">
                                    ORD-{String(o.id).padStart(3, '0')}
                                  </span>
                                  <strong>S/ {Number(o.costoEstimado).toFixed(2)}</strong>
                                </div>
                                <div className="kanban-card-title">
                                  {eq
                                    ? `${eq.codigo} • ${eq.marca} ${eq.modelo}`
                                    : `Equipo #${o.idEquipo}`}
                                </div>
                                <div className="kanban-card-sub">
                                  Cliente: {cli ? `${cli.nombres} ${cli.apellidos}` : '—'}
                                </div>
                                <div style={{ fontSize: '0.82rem', color: '#334155' }}>
                                  {o.descripcion}
                                </div>
                                <div className="kanban-actions">
                                  {ESTADOS.filter((s) => s.key !== o.estado).map((s) => (
                                    <button
                                      key={s.key}
                                      type="button"
                                      className="btn btn-outline btn-xs"
                                      onClick={() => handleCambiarEstado(o.id, s.key)}
                                    >
                                      → {s.label}
                                    </button>
                                  ))}
                                </div>
                              </div>
                            );
                          })}
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* ==================== VISTA 3: INVENTARIO DE EQUIPOS ==================== */}
          {activeView === 'equipos' && (
            <div className="panel-card">
              <div className="panel-header">
                <div>
                  <h2>Inventario de Equipos</h2>
                  <p>Unidades vinculadas a su respectivo cliente propietario</p>
                </div>
                <button
                  type="button"
                  className="btn btn-primary btn-xs"
                  onClick={() => {
                    setEditingEquipoId(null);
                    setEquipoForm({
                      codigo: `EQ-00${equipos.length + 1}`,
                      tipo: 'Laptop',
                      marca: '',
                      modelo: '',
                      idCliente: clientes[0]?.id ? String(clientes[0].id) : '',
                    });
                    setModalEquipo(true);
                  }}
                >
                  + Registrar Equipo
                </button>
              </div>

              <table className="admin-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Código Único</th>
                    <th>Tipo</th>
                    <th>Marca</th>
                    <th>Modelo</th>
                    <th>Cliente Propietario</th>
                    <th>Órdenes</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {equipos.map((eq) => {
                    const cli = getCliente(eq.idCliente);
                    const totalOrd = ordenes.filter((o) => o.idEquipo === eq.id).length;
                    return (
                      <tr key={eq.id}>
                        <td>#{eq.id}</td>
                        <td>
                          <span className="code-tag">{eq.codigo}</span>
                        </td>
                        <td>{eq.tipo}</td>
                        <td>
                          <strong>{eq.marca}</strong>
                        </td>
                        <td>{eq.modelo}</td>
                        <td>
                          {cli ? (
                            <div>
                              <strong>
                                {cli.nombres} {cli.apellidos}
                              </strong>{' '}
                              <span style={{ color: '#64748b', fontSize: '0.78rem' }}>
                                (ID #{cli.id})
                              </span>
                            </div>
                          ) : (
                            `Cliente ID #${eq.idCliente}`
                          )}
                        </td>
                        <td>{totalOrd} orden(es)</td>
                        <td>
                          <div style={{ display: 'flex', gap: '6px' }}>
                            <button
                              type="button"
                              className="btn btn-outline btn-xs"
                              onClick={() => {
                                setEditingEquipoId(eq.id);
                                setEquipoForm({
                                  codigo: eq.codigo,
                                  tipo: eq.tipo,
                                  marca: eq.marca,
                                  modelo: eq.modelo,
                                  idCliente: String(eq.idCliente),
                                });
                                setModalEquipo(true);
                              }}
                            >
                              Editar
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger btn-xs"
                              onClick={() => handleEliminarEquipo(eq.id)}
                            >
                              Eliminar
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}

          {/* ==================== VISTA 4: DIRECTORIO DE CLIENTES ==================== */}
          {activeView === 'clientes' && (
            <div className="panel-card">
              <div className="panel-header">
                <div>
                  <h2>Directorio de Clientes</h2>
                  <p>Registro maestro de clientes en bd_cliente</p>
                </div>
                <button
                  type="button"
                  className="btn btn-primary btn-xs"
                  onClick={() => {
                    setEditingClienteId(null);
                    setClienteForm({ nombres: '', apellidos: '', telefono: '', email: '' });
                    setModalCliente(true);
                  }}
                >
                  + Nuevo Cliente
                </button>
              </div>

              <table className="admin-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Nombres y Apellidos</th>
                    <th>Teléfono</th>
                    <th>Correo Electrónico</th>
                    <th>Equipos Registrados</th>
                    <th>Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {clientes.map((c) => {
                    const cantEq = equipos.filter((e) => e.idCliente === c.id).length;
                    return (
                      <tr key={c.id}>
                        <td>
                          <span className="code-tag">CLI-{String(c.id).padStart(3, '0')}</span>
                        </td>
                        <td>
                          <strong>
                            {c.nombres} {c.apellidos}
                          </strong>
                        </td>
                        <td>{c.telefono || '—'}</td>
                        <td>{c.email || '—'}</td>
                        <td>{cantEq} equipo(s)</td>
                        <td>
                          <div style={{ display: 'flex', gap: '6px' }}>
                            <button
                              type="button"
                              className="btn btn-outline btn-xs"
                              onClick={() => {
                                setEditingClienteId(c.id);
                                setClienteForm({
                                  nombres: c.nombres,
                                  apellidos: c.apellidos,
                                  telefono: c.telefono || '',
                                  email: c.email || '',
                                });
                                setModalCliente(true);
                              }}
                            >
                              Editar
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger btn-xs"
                              onClick={() => handleEliminarCliente(c.id)}
                            >
                              Eliminar
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}

          {activeView === 'monitoreo' && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '18px' }}>
              <div className="kpi-row">
                {[
                  { key: 'gateway', name: 'api-gateway (:8080)', desc: 'Spring Cloud Gateway' },
                  { key: 'cliente', name: 'cliente-service (:8081)', desc: 'MySQL bd_cliente' },
                  { key: 'equipo', name: 'equipo-service (:8082)', desc: 'OpenFeign -> cliente-service' },
                  { key: 'orden', name: 'orden-servicio (:8083)', desc: 'OpenFeign -> equipo-service' },
                ].map((svc) => {
                  const st = healthMap[svc.key] || 'UNKNOWN';
                  const isUp = st === 'UP';
                  return (
                    <div key={svc.key} className="kpi-box" style={{ flexDirection: "column", gap: "6px" }}>
                      <div className="kpi-label">{svc.name}</div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: '10px', marginTop: '8px' }}>
                        <span
                          style={{
                            padding: '4px 10px',
                            borderRadius: '999px',
                            fontWeight: 700,
                            fontSize: '12px',
                            background: isUp ? '#dcfce7' : '#fee2e2',
                            color: isUp ? '#166534' : '#991b1b',
                          }}
                        >
                          Actuator: {st}
                        </span>
                      </div>
                      <div className="kpi-sub" style={{ marginTop: '8px' }}>{svc.desc}</div>
                    </div>
                  );
                })}
              </div>

              <div className="panel-card" style={{ padding: '18px' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '10px', marginBottom: '14px' }}>
                  <div>
                    <h3 style={{ margin: 0, fontSize: '15px' }}>Estado de Circuit Breakers (Resilience4j) &amp; Plataformas de Monitoreo</h3>
                    <p style={{ margin: '4px 0 0', fontSize: '12.5px', color: '#64748b' }}>
                      Supervisión de tolerancia a fallos y enlaces directos a Eureka, Prometheus y Grafana
                    </p>
                  </div>
                  <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                    <button type="button" className="btn btn-outline btn-xs" onClick={cargarMonitoreo}>
                      {loadingMonitor ? 'Actualizando...' : 'Refrescar Estado'}
                    </button>
                    <a href={EUREKA_URL} target="_blank" rel="noreferrer" className="btn btn-outline btn-xs" style={{ textDecoration: 'none' }}>
                      Abrir Eureka
                    </a>
                    <a href={PROMETHEUS_URL} target="_blank" rel="noreferrer" className="btn btn-outline btn-xs" style={{ textDecoration: 'none' }}>
                      Abrir Prometheus
                    </a>
                    <a href={GRAFANA_URL} target="_blank" rel="noreferrer" className="btn btn-primary btn-xs" style={{ textDecoration: 'none' }}>
                      Abrir Grafana Dashboard
                    </a>
                  </div>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '14px' }}>
                  {[
                    { id: 'clienteServiceCB', title: 'clienteServiceCB (en equipo-service)', data: cbMap.clienteServiceCB },
                    { id: 'equipoServiceCB', title: 'equipoServiceCB (en orden-servicio-service)', data: cbMap.equipoServiceCB },
                  ].map((cb) => {
                    const state = cb.data?.state || 'CLOSED';
                    const isOpen = state === 'OPEN';
                    return (
                      <div key={cb.id} style={{ border: '1px solid #e2e8f0', borderRadius: '10px', padding: '14px', background: '#f8fafc' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                          <strong style={{ fontSize: '13.5px' }}>{cb.title}</strong>
                          <span
                            style={{
                              padding: '3px 9px',
                              borderRadius: '999px',
                              fontSize: '11.5px',
                              fontWeight: 700,
                              background: isOpen ? '#fee2e2' : '#dbeafe',
                              color: isOpen ? '#991b1b' : '#1e40af',
                            }}
                          >
                            {state}
                          </span>
                        </div>
                        <div style={{ marginTop: '10px', fontSize: '12.5px', color: '#475569', display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '6px' }}>
                          <div>Llamadas en ventana: <strong>{cb.data?.bufferedCalls ?? 0}</strong></div>
                          <div>Llamadas fallidas: <strong>{cb.data?.failedCalls ?? 0}</strong></div>
                          <div>Tasa de fallos: <strong>{cb.data?.failureRate ?? '0.0'}%</strong></div>
                          <div>No permitidas (OPEN): <strong>{cb.data?.notPermittedCalls ?? 0}</strong></div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </div>

              <div className="panel-card" style={{ padding: '18px' }}>
                <h3 style={{ margin: '0 0 6px', fontSize: '15px' }}>Verificador en Vivo: Comunicación OpenFeign &amp; Método Fallback</h3>
                <p style={{ margin: '0 0 14px', fontSize: '12.5px', color: '#64748b' }}>
                  Ejecuta una consulta inter-servicio a través del API Gateway para comprobar los datos enriquecidos por OpenFeign o la respuesta alternativa de Resilience4j si un servicio está apagado.
                </p>
                <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap', marginBottom: '14px' }}>
                  {ordenes[0] && (
                    <button
                      type="button"
                      className="btn btn-primary btn-xs"
                      onClick={() => probarOpenFeign(`/api/ordenes/${ordenes[0].id}/detalle`, `Orden #${ordenes[0].id} -> Equipo (OpenFeign)`)}
                    >
                      Probar Orden #{ordenes[0].id} -&gt; Equipo (OpenFeign)
                    </button>
                  )}
                  {equipos[0] && (
                    <button
                      type="button"
                      className="btn btn-outline btn-xs"
                      onClick={() => probarOpenFeign(`/api/equipos/${equipos[0].id}/detalle`, `Equipo #${equipos[0].id} -> Cliente (OpenFeign)`)}
                    >
                      Probar Equipo #{equipos[0].id} -&gt; Cliente (OpenFeign)
                    </button>
                  )}
                </div>

                {feignTestResult && (
                  <div style={{ border: '1px solid #cbd5e1', borderRadius: '8px', overflow: 'hidden' }}>
                    <div
                      style={{
                        padding: '10px 14px',
                        background: feignTestResult.fallbackActivo ? '#fef3c7' : '#dcfce7',
                        color: feignTestResult.fallbackActivo ? '#92400e' : '#166534',
                        fontWeight: 700,
                        fontSize: '12.5px',
                        display: 'flex',
                        justifyContent: 'space-between',
                      }}
                    >
                      <span>
                        {feignTestResult.fallbackActivo
                          ? 'TOLERANCIA A FALLOS ACTIVA: Respondió el método Fallback de Resilience4j'
                          : 'COMUNICACIÓN NORMAL EXITOSA: Datos obtenidos vía OpenFeign + Eureka'}
                      </span>
                      <span>HTTP {feignTestResult.status}</span>
                    </div>
                    <pre
                      style={{
                        margin: 0,
                        padding: '12px 14px',
                        background: '#0f172a',
                        color: '#f8fafc',
                        fontSize: '12px',
                        overflowX: 'auto',
                      }}
                    >
                      {JSON.stringify(feignTestResult.data, null, 2)}
                    </pre>
                  </div>
                )}
              </div>
            </div>
          )}
        </main>
      </div>

      {/* ==================== MODAL: CREAR ORDEN ==================== */}
      {modalOrden && (
        <div className="modal-overlay" onClick={() => setModalOrden(false)}>
          <div className="modal-window" onClick={(e) => e.stopPropagation()}>
            <div className="modal-top">
              <h3>Nueva Orden de Servicio</h3>
              <button
                type="button"
                className="btn btn-outline btn-xs"
                onClick={() => setModalOrden(false)}
              >
                ✕
              </button>
            </div>
            <form onSubmit={handleCrearOrden}>
              <div className="input-block">
                <label>Equipo a intervenir *</label>
                <select
                  value={ordenForm.idEquipo}
                  onChange={(e) => setOrdenForm({ ...ordenForm, idEquipo: e.target.value })}
                  required
                >
                  <option value="">Seleccione un equipo...</option>
                  {equipos.map((eq) => {
                    const cli = getCliente(eq.idCliente);
                    return (
                      <option key={eq.id} value={eq.id}>
                        {eq.codigo} — {eq.tipo} {eq.marca} {eq.modelo} (
                        {cli ? `${cli.nombres} ${cli.apellidos}` : `ID #${eq.idCliente}`})
                      </option>
                    );
                  })}
                </select>
              </div>

              <div className="form-grid-2">
                <div className="input-block">
                  <label>Fecha de Ingreso</label>
                  <input
                    type="text"
                    value={ordenForm.fechaIngreso}
                    onChange={(e) => setOrdenForm({ ...ordenForm, fechaIngreso: e.target.value })}
                  />
                </div>
                <div className="input-block">
                  <label>Costo Estimado (S/) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={ordenForm.costoEstimado}
                    onChange={(e) => setOrdenForm({ ...ordenForm, costoEstimado: e.target.value })}
                    required
                  />
                </div>
              </div>

              <div className="input-block">
                <label>Descripción técnica / diagnóstico inicial *</label>
                <textarea
                  rows="3"
                  value={ordenForm.descripcion}
                  onChange={(e) => setOrdenForm({ ...ordenForm, descripcion: e.target.value })}
                  placeholder="Ej. El equipo no enciende, revisión de circuito de carga..."
                  required
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '14px' }}>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setModalOrden(false)}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn btn-primary">
                  Registrar Orden
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ==================== MODAL: CREAR / EDITAR EQUIPO ==================== */}
      {modalEquipo && (
        <div className="modal-overlay" onClick={() => setModalEquipo(false)}>
          <div className="modal-window" onClick={(e) => e.stopPropagation()}>
            <div className="modal-top">
              <h3>{editingEquipoId ? 'Editar Equipo' : 'Registrar Nuevo Equipo'}</h3>
              <button
                type="button"
                className="btn btn-outline btn-xs"
                onClick={() => setModalEquipo(false)}
              >
                ✕
              </button>
            </div>
            <form onSubmit={handleGuardarEquipo}>
              <div className="form-grid-2">
                <div className="input-block">
                  <label>Código del Equipo *</label>
                  <input
                    type="text"
                    value={equipoForm.codigo}
                    onChange={(e) => setEquipoForm({ ...equipoForm, codigo: e.target.value })}
                    placeholder="EQ-105"
                    required
                  />
                </div>
                <div className="input-block">
                  <label>Tipo *</label>
                  <select
                    value={equipoForm.tipo}
                    onChange={(e) => setEquipoForm({ ...equipoForm, tipo: e.target.value })}
                  >
                    <option value="Laptop">Laptop</option>
                    <option value="PC de Escritorio">PC de Escritorio</option>
                    <option value="Impresora">Impresora</option>
                    <option value="Monitor">Monitor</option>
                    <option value="Servidor">Servidor</option>
                  </select>
                </div>
              </div>

              <div className="form-grid-2">
                <div className="input-block">
                  <label>Marca *</label>
                  <input
                    type="text"
                    value={equipoForm.marca}
                    onChange={(e) => setEquipoForm({ ...equipoForm, marca: e.target.value })}
                    placeholder="Lenovo, HP, Dell..."
                    required
                  />
                </div>
                <div className="input-block">
                  <label>Modelo *</label>
                  <input
                    type="text"
                    value={equipoForm.modelo}
                    onChange={(e) => setEquipoForm({ ...equipoForm, modelo: e.target.value })}
                    placeholder="ThinkPad T14"
                    required
                  />
                </div>
              </div>

              <div className="input-block">
                <label>Cliente Propietario *</label>
                <select
                  value={equipoForm.idCliente}
                  onChange={(e) => setEquipoForm({ ...equipoForm, idCliente: e.target.value })}
                  required
                >
                  <option value="">Seleccione un cliente...</option>
                  {clientes.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.nombres} {c.apellidos} (ID #{c.id})
                    </option>
                  ))}
                </select>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '14px' }}>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setModalEquipo(false)}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn btn-primary">
                  {editingEquipoId ? 'Actualizar Equipo' : 'Guardar Equipo'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* ==================== MODAL: CREAR / EDITAR CLIENTE ==================== */}
      {modalCliente && (
        <div className="modal-overlay" onClick={() => setModalCliente(false)}>
          <div className="modal-window" onClick={(e) => e.stopPropagation()}>
            <div className="modal-top">
              <h3>{editingClienteId ? 'Editar Cliente' : 'Registrar Nuevo Cliente'}</h3>
              <button
                type="button"
                className="btn btn-outline btn-xs"
                onClick={() => setModalCliente(false)}
              >
                ✕
              </button>
            </div>
            <form onSubmit={handleGuardarCliente}>
              <div className="form-grid-2">
                <div className="input-block">
                  <label>Nombres *</label>
                  <input
                    type="text"
                    value={clienteForm.nombres}
                    onChange={(e) => setClienteForm({ ...clienteForm, nombres: e.target.value })}
                    placeholder="Ana"
                    required
                  />
                </div>
                <div className="input-block">
                  <label>Apellidos *</label>
                  <input
                    type="text"
                    value={clienteForm.apellidos}
                    onChange={(e) => setClienteForm({ ...clienteForm, apellidos: e.target.value })}
                    placeholder="Torres"
                    required
                  />
                </div>
              </div>

              <div className="form-grid-2">
                <div className="input-block">
                  <label>Teléfono</label>
                  <input
                    type="text"
                    value={clienteForm.telefono}
                    onChange={(e) => setClienteForm({ ...clienteForm, telefono: e.target.value })}
                    placeholder="999888777"
                  />
                </div>
                <div className="input-block">
                  <label>Email</label>
                  <input
                    type="email"
                    value={clienteForm.email}
                    onChange={(e) => setClienteForm({ ...clienteForm, email: e.target.value })}
                    placeholder="ana@correo.com"
                  />
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '8px', marginTop: '14px' }}>
                <button
                  type="button"
                  className="btn btn-outline"
                  onClick={() => setModalCliente(false)}
                >
                  Cancelar
                </button>
                <button type="submit" className="btn btn-primary">
                  {editingClienteId ? 'Guardar Cambios' : 'Registrar Cliente'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
