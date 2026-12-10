'use strict';

// Change this only if the backend runs at a different address.
const API_BASE = 'http://localhost:8081/api';
const STORAGE_KEY = 'campusTechHub.session';
const labels = { SCHEDULED: 'Programado', IN_PROGRESS: 'En curso', COMPLETED: 'Finalizado', CANCELLED: 'Cancelado', ACTIVE: 'Activa' };
const state = { session: null, page: 'workshops', workshops: [], enrollments: null, filters: { status: '', category: '' } };
const $ = selector => document.querySelector(selector);
const escapeHTML = value => String(value ?? '').replace(/[&<>"']/g, character => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[character]));
const statusLabel = value => labels[value] || value || 'Sin estado';
const formatDate = value => { if (!value) return 'Fecha por confirmar'; const date = new Date(value); return Number.isNaN(date.getTime()) ? String(value) : new Intl.DateTimeFormat('es-CO', { dateStyle: 'medium', timeStyle: 'short' }).format(date); };
const safeDate = value => escapeHTML(formatDate(value));

function decodePayload(token) {
  try {
    const encoded = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const binary = atob(encoded.padEnd(Math.ceil(encoded.length / 4) * 4, '='));
    return JSON.parse(new TextDecoder().decode(Uint8Array.from(binary, c => c.charCodeAt(0))));
  } catch { return {}; }
}
function getRole(data, claims) {
  let role = data.role ?? data.rol ?? claims.roles ?? claims.role ?? claims.authorities;
  if (Array.isArray(role)) role = role.find(item => ['ADMIN', 'USER', 'ROLE_ADMIN', 'ROLE_USER'].includes(item));
  return String(role || '').replace(/^ROLE_/, '').toUpperCase();
}
function readSession() {
  try { return JSON.parse(localStorage.getItem(STORAGE_KEY) || 'null'); } catch { return null; }
}
let sessionTimer;
function scheduleSessionExpiry() {
  clearTimeout(sessionTimer);
  if (!state.session?.expiresAt) return;
  const remaining = state.session.expiresAt - Date.now();
  if (remaining <= 0) { logout('Tu sesión terminó. Inicia sesión nuevamente.'); return; }
  sessionTimer = setTimeout(() => {
    if (isExpired(state.session)) logout('Tu sesión terminó. Inicia sesión nuevamente.');
    else scheduleSessionExpiry();
  }, Math.min(remaining, 2147483647));
}
function saveSession(session) { state.session = session; localStorage.setItem(STORAGE_KEY, JSON.stringify(session)); scheduleSessionExpiry(); }
function isExpired(session) { return !session || !Number.isFinite(session.expiresAt) || session.expiresAt <= Date.now(); }
function logout(message = '') {
  clearTimeout(sessionTimer);
  localStorage.removeItem(STORAGE_KEY); state.session = null; state.enrollments = null; state.workshops = [];
  $('#appView').hidden = true; $('#loginView').hidden = false; $('#modal').hidden = true;
  document.body.style.overflow = '';
  $('#password').value = '';
  const error = $('#loginError'); error.hidden = !message; error.textContent = message;
}
let noticeTimer;
function notify(message, type = 'success') {
  const notice = $('#notice'); notice.textContent = message; notice.className = `alert ${type}`; notice.hidden = false;
  clearTimeout(noticeTimer); noticeTimer = setTimeout(() => { notice.hidden = true; }, 6500);
}
function errorMessage(data, fallback) {
  if (typeof data === 'string') return data;
  return data?.message || data?.detail || data?.error || fallback;
}
async function request(path, options = {}) {
  const { authenticated = true, ...config } = options;
  const headers = new Headers(config.headers || {}); headers.set('Content-Type', 'application/json');
  if (authenticated) {
    if (isExpired(state.session)) { logout('Tu sesión terminó. Inicia sesión nuevamente.'); throw new Error('Tu sesión terminó.'); }
    headers.set('Authorization', `Bearer ${state.session.token}`);
  }
  let response;
  try { response = await fetch(`${API_BASE}${path}`, { ...config, headers }); }
  catch { throw new Error('No pudimos conectar con el servidor. Comprueba que el backend esté encendido.'); }
  const body = await response.text(); let data = null;
  if (body) { try { data = JSON.parse(body); } catch { data = body; } }
  if (!response.ok) {
    const message = errorMessage(data, `No se pudo completar la solicitud (${response.status}).`);
    if (response.status === 401 && authenticated) { logout('Tu sesión no es válida o ha vencido. Inicia sesión nuevamente.'); }
    if (response.status === 403) throw new Error('No tienes permisos para realizar esta acción.');
    if (response.status === 501) throw new Error('Esta función aún no está disponible. Inténtalo más tarde.');
    throw new Error(message);
  }
  return data;
}
function modal(title, body) { $('#modalTitle').textContent = title; $('#modalBody').innerHTML = body; $('#modal').hidden = false; document.body.style.overflow = 'hidden'; $('#closeModal').focus(); }
function closeModal() { $('#modal').hidden = true; document.body.style.overflow = ''; }
function loading(text = 'Cargando información...') { return `<div class="loading"><span class="spinner"></span>${escapeHTML(text)}</div>`; }
function empty(title, description, icon = '✳') { return `<div class="empty"><div class="empty-icon">${icon}</div><h3>${escapeHTML(title)}</h3><p>${escapeHTML(description)}</p></div>`; }
function heading(kicker, title, description, action = '') { return `<div class="page-heading"><div><div class="section-label">${escapeHTML(kicker)} <span>✳</span></div><h1>${escapeHTML(title)}<span class="blue-dot">.</span></h1><p>${escapeHTML(description)}</p></div>${action}</div>`; }
function renderNavigation() {
  const admin = state.session.role === 'ADMIN';
  const links = [{ id:'workshops', icon:'▦', label:'Explorar talleres' }, ...(admin ? [{id:'users',icon:'♙',label:'Usuarios'}] : [{id:'enrollments',icon:'♡',label:'Mis inscripciones'}])];
  $('#navigation').innerHTML = links.map(link => `<button class="nav-link ${state.page === link.id ? 'active' : ''}" data-nav="${link.id}"><span class="nav-icon">${link.icon}</span>${link.label}</button>`).join('');
  $('#userName').textContent = state.session.name; $('#userRole').textContent = admin ? 'Administrador' : 'Participante'; $('#avatar').textContent = state.session.name.charAt(0).toUpperCase();
}
function showApp() { $('#loginView').hidden = true; $('#appView').hidden = false; renderNavigation(); navigate('workshops'); }
async function navigate(page) {
  state.page = page; $('#notice').hidden = true; renderNavigation(); $('.sidebar').classList.remove('open'); closeModal();
  if (page === 'workshops') return renderWorkshops();
  if (page === 'enrollments') return renderEnrollments();
  if (page === 'users' && state.session.role === 'ADMIN') return renderUsers();
}
function workshopCard(workshop, index) {
  const admin = state.session.role === 'ADMIN';
  const id = encodeURIComponent(workshop.id); const active = (state.enrollments || []).some(e => String(e.workshopId) === String(workshop.id) && e.status === 'ACTIVE');
  const enrolledKnown = Array.isArray(state.enrollments);
  const available = Number(workshop.availableSeats); const hasCapacity = Number.isFinite(available) && available > 0;
  const canEnroll = workshop.status === 'SCHEDULED' && hasCapacity && enrolledKnown && !active;
  let enrollmentLabel = active ? 'Ya estás inscrito' : (!enrolledKnown ? 'Inscripciones no disponibles' : workshop.status !== 'SCHEDULED' ? 'Inscripción cerrada' : !hasCapacity ? 'Sin cupos' : 'Inscribirme');
  const seats = Number.isFinite(available) ? `${available} de ${escapeHTML(workshop.maxCapacity)} cupos disponibles` : 'Cupos por consultar';
  return `<article class="workshop-card"><div class="card-top alt-${index % 3}"><span class="category-label">${escapeHTML(workshop.category || 'Taller')}</span></div><div class="card-body"><span class="card-status ${workshop.status === 'SCHEDULED' ? '' : 'inactive'}">${escapeHTML(statusLabel(workshop.status))}</span><h3>${escapeHTML(workshop.title)}</h3><div class="card-desc">${escapeHTML(workshop.description)}</div><div class="card-meta"><span>◷ &nbsp; ${safeDate(workshop.dateTime)}</span><span>♙ &nbsp; ${escapeHTML(workshop.mentor)}</span><span>◉ &nbsp; ${seats}</span></div><div class="card-actions"><button class="button outline small" data-action="details" data-id="${id}">Ver detalle</button>${admin ? `<button class="button secondary small" data-action="edit" data-id="${id}">Editar</button><button class="button secondary small" data-action="attendees" data-id="${id}">Inscritos</button><button class="button outline small" data-action="status" data-id="${id}">Cambiar estado</button>` : `<button class="button primary small" data-action="enroll" data-id="${id}" ${canEnroll ? '' : 'disabled'}>${enrollmentLabel}</button>`}</div></div></article>`;
}
async function renderWorkshops() {
  const page = $('#page'); const admin = state.session.role === 'ADMIN';
  page.innerHTML = `${heading('DESCUBRE Y APRENDE', 'Explora talleres', 'Encuentra tu próxima oportunidad para aprender y conectar.', admin ? '<button class="button primary" data-action="create-workshop">＋ Crear taller</button>' : '')}<div class="hero"><div><div class="eyebrow light"><span></span> IDEAS QUE SE COMPARTEN</div><h2>Siempre hay algo nuevo por aprender.</h2><p>Encuentra un espacio para desarrollar tus habilidades.</p></div><div class="hero-pill">CRECEMOS JUNTOS ✳</div></div><form id="filterForm" class="toolbar"><label class="search">Categoría<input name="category" value="${escapeHTML(state.filters.category)}" placeholder="Ej. Frontend, Java, bases de datos"></label><label>Estado<select name="status"><option value="">Todos los estados</option>${['SCHEDULED','IN_PROGRESS','COMPLETED','CANCELLED'].map(s=>`<option value="${s}" ${state.filters.status === s ? 'selected' : ''}>${statusLabel(s)}</option>`).join('')}</select></label><button class="button primary" type="submit">Buscar</button><button class="button outline" type="button" data-action="clear-filters">Limpiar</button></form><div id="workshopWarning"></div><div id="workshopResults">${loading('Buscando talleres...')}</div>`;
  try {
    const query = new URLSearchParams(); if (state.filters.status) query.set('status', state.filters.status); if (state.filters.category.trim()) query.set('category', state.filters.category.trim());
    const workshopsPromise = request(`/workshops${query.size ? '?' + query : ''}`);
    const enrollmentPromise = admin ? Promise.resolve(null) : request('/enrollments/my').catch(error => ({ error: error.message }));
    const [workshops, enrollments] = await Promise.all([workshopsPromise, enrollmentPromise]);
    if (state.page !== 'workshops' || !state.session) return;
    if (!Array.isArray(workshops)) throw new Error('La respuesta de talleres no tiene el formato esperado.');
    state.workshops = workshops; state.enrollments = Array.isArray(enrollments) ? enrollments : null;
    if (!admin && enrollments?.error) $('#workshopWarning').innerHTML = `<div class="alert warning">${escapeHTML(enrollments.error)} No podemos comprobar tus inscripciones en este momento.</div>`;
    $('#workshopResults').innerHTML = workshops.length ? `<div class="grid">${workshops.map(workshopCard).join('')}</div>` : empty('No encontramos talleres', 'Prueba con otros filtros o vuelve más tarde.', '⌕');
  } catch (error) { if (state.session && state.page === 'workshops') $('#workshopResults').innerHTML = `<div class="alert error" role="alert">${escapeHTML(error.message)}</div>`; }
}
async function renderEnrollments() {
  const page = $('#page'); page.innerHTML = `${heading('TU APRENDIZAJE', 'Mis inscripciones', 'Consulta tus talleres y administra tu participación.')}<div id="enrollmentResults">${loading()}</div>`;
  try {
    const items = await request('/enrollments/my'); if (state.page !== 'enrollments') return;
    if (!Array.isArray(items)) throw new Error('La respuesta de inscripciones no tiene el formato esperado.');
    state.enrollments = items;
    let workshops = [];
    try { const data = await request('/workshops'); if (Array.isArray(data)) workshops = data; } catch { /* The history remains readable; cancellation stays disabled. */ }
    if (state.page !== 'enrollments' || !state.session) return;
    $('#enrollmentResults').innerHTML = items.length ? `<div class="list">${items.map(item => {
      const workshop = workshops.find(w => String(w.id) === String(item.workshopId));
      const canCancel = item.status === 'ACTIVE' && workshop?.status === 'SCHEDULED';
      return `<article class="list-item"><div><h3>${escapeHTML(item.workshopTitle || `Taller #${item.workshopId}`)}</h3><p>Inscripción: ${safeDate(item.enrolledAt)}${workshop ? ` · Taller: ${safeDate(workshop.dateTime)}` : ''}</p></div><div class="list-actions"><span class="badge ${item.status === 'ACTIVE' ? '' : 'inactive'}">${escapeHTML(statusLabel(item.status))}</span>${item.status === 'ACTIVE' ? `<button class="button danger small" data-action="cancel" data-id="${encodeURIComponent(item.workshopId)}" ${canCancel ? '' : 'disabled'} title="${canCancel ? 'Cancelar inscripción' : 'La cancelación requiere un taller programado'}">Cancelar inscripción</button>` : ''}</div></article>`;
    }).join('')}</div>` : empty('Todavía no tienes inscripciones', 'Explora los talleres y encuentra uno para ti.');
  } catch (error) { if (state.session && state.page === 'enrollments') $('#enrollmentResults').innerHTML = `<div class="alert error" role="alert">${escapeHTML(error.message)}</div>`; }
}
async function renderUsers() {
  const page = $('#page'); page.innerHTML = `${heading('ADMINISTRACIÓN', 'Gestión de usuarios', 'Administra el acceso de tu comunidad.', '<button class="button primary" data-action="create-user">＋ Crear usuario</button>')}<div id="userResults" class="panel">${loading()}</div>`;
  try { const users = await request('/users'); if (state.page !== 'users') return; if (!Array.isArray(users)) throw new Error('La respuesta de usuarios no tiene el formato esperado.');
    $('#userResults').innerHTML = users.length ? `<div class="table-wrap"><table class="data-table"><thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th></tr></thead><tbody>${users.map(u => `<tr><td>${escapeHTML(u.name)}</td><td>${escapeHTML(u.email)}</td><td><span class="badge">${u.role === 'ADMIN' ? 'Administrador' : 'Participante'}</span></td></tr>`).join('')}</tbody></table></div>` : empty('Aún no hay usuarios', 'Crea el primer usuario desde el botón superior.');
  } catch (error) { if (state.session && state.page === 'users') $('#userResults').innerHTML = `<div class="alert error" role="alert">${escapeHTML(error.message)}</div>`; }
}
function inputField(name, label, type, value = '', options = '') { return `<label>${label}<input name="${name}" type="${type}" value="${escapeHTML(value)}" ${options}></label>`; }
function workshopForm(workshop = null) {
  const editing = Boolean(workshop); modal(editing ? 'Editar taller' : 'Crear taller', `<form id="workshopForm" class="form-grid"><label class="wide">Título<input name="title" maxlength="150" value="${escapeHTML(workshop?.title || '')}" required></label><label class="wide">Descripción<textarea name="description" maxlength="2000" required>${escapeHTML(workshop?.description || '')}</textarea></label>${inputField('mentor','Mentor','text',workshop?.mentor,'maxlength="150" required')}${inputField('category','Categoría','text',workshop?.category,'maxlength="150" required')}${inputField('dateTime','Fecha y hora','datetime-local',workshop?.dateTime?.slice(0,16),'required')}${inputField('maxCapacity','Capacidad máxima','number',workshop?.maxCapacity,'min="1" max="500" required')}<div class="wide"><div id="formError" class="alert error" role="alert" hidden></div><div class="form-actions"><button type="button" class="button outline" data-close>Cancelar</button><button class="button primary" type="submit">${editing ? 'Guardar cambios' : 'Crear taller'}</button></div></div></form>`);
  $('#workshopForm').addEventListener('submit', async event => { event.preventDefault(); const form = event.currentTarget; const values = Object.fromEntries(new FormData(form)); values.maxCapacity = Number(values.maxCapacity); if (values.dateTime.length === 16) values.dateTime += ':00';
    await submitForm(form, async () => { await request(editing ? `/workshops/${encodeURIComponent(workshop.id)}` : '/workshops', { method: editing ? 'PUT' : 'POST', body: JSON.stringify(values) }); closeModal(); await renderWorkshops(); notify(editing ? 'Taller actualizado correctamente.' : 'Taller creado correctamente.'); });
  });
}
function userForm() {
  modal('Crear usuario', `<form id="userForm" class="form-grid">${inputField('name','Nombre completo','text','','maxlength="100" required')}${inputField('email','Correo electrónico','email','','maxlength="150" required')}${inputField('password','Contraseña','password','','minlength="8" required autocomplete="new-password"')}<label>Rol<select name="role" required><option value="USER">Participante</option><option value="ADMIN">Administrador</option></select></label><div class="wide"><div id="formError" class="alert error" role="alert" hidden></div><div class="form-actions"><button type="button" class="button outline" data-close>Cancelar</button><button class="button primary" type="submit">Crear usuario</button></div></div></form>`);
  $('#userForm').addEventListener('submit', async event => { event.preventDefault(); const form=event.currentTarget; const values=Object.fromEntries(new FormData(form)); if (new TextEncoder().encode(values.password).length > 72) return showFormError('La contraseña no puede superar 72 bytes.');
    await submitForm(form, async () => { await request('/users', {method:'POST',body:JSON.stringify(values)}); form.reset(); closeModal(); await renderUsers(); notify('Usuario creado correctamente.'); });
  });
}
function showFormError(message) { const box=$('#formError'); if (box) { box.textContent=message; box.hidden=false; } }
async function submitForm(form, operation) { const button=form.querySelector('[type="submit"]'); const old=button.textContent; button.disabled=true; button.textContent='Guardando...'; try { await operation(); } catch(error) { showFormError(error.message); } finally { button.disabled=false; button.textContent=old; } }
async function showDetails(id) {
  modal('Detalle del taller', loading());
  try { const w=await request(`/workshops/${id}`); if ($('#modal').hidden) return; $('#modalBody').innerHTML=`<span class="badge">${escapeHTML(statusLabel(w.status))}</span><h3>${escapeHTML(w.title)}</h3><p class="muted">${escapeHTML(w.description)}</p><div class="detail-grid"><div class="detail-box"><small>Mentor</small><strong>${escapeHTML(w.mentor)}</strong></div><div class="detail-box"><small>Categoría</small><strong>${escapeHTML(w.category)}</strong></div><div class="detail-box"><small>Fecha y hora</small><strong>${safeDate(w.dateTime)}</strong></div><div class="detail-box"><small>Cupos disponibles</small><strong>${escapeHTML(w.availableSeats)} de ${escapeHTML(w.maxCapacity)}</strong></div></div>`; }
  catch(error) { $('#modalBody').innerHTML=`<div class="alert error">${escapeHTML(error.message)}</div>`; }
}
async function showAttendees(id) {
  modal('Personas inscritas', loading());
  try { const items=await request(`/workshops/${id}/enrollments`); if (!Array.isArray(items)) throw new Error('No se pudo mostrar la lista de inscritos.');
    $('#modalBody').innerHTML=items.length ? `<div class="list">${items.map(item=>`<div class="list-item"><div><h3>${escapeHTML(item.userName || 'Participante')}</h3><p>ID de usuario: ${escapeHTML(item.userId)} · ${safeDate(item.enrolledAt)}</p></div></div>`).join('')}</div>` : empty('Sin inscripciones activas','Aún no hay personas inscritas en este taller.');
  } catch(error) { $('#modalBody').innerHTML=`<div class="alert error">${escapeHTML(error.message)}</div>`; }
}
function statusForm(workshop) {
  modal('Cambiar estado', `<form id="statusForm" class="form-stack"><p class="muted">Actualiza el estado de <strong>${escapeHTML(workshop.title)}</strong>.</p><label>Estado<select name="status">${['SCHEDULED','IN_PROGRESS','COMPLETED','CANCELLED'].map(s=>`<option value="${s}" ${workshop.status===s?'selected':''}>${statusLabel(s)}</option>`).join('')}</select></label><div id="formError" class="alert error" role="alert" hidden></div><div class="form-actions"><button type="button" class="button outline" data-close>Volver</button><button class="button primary" type="submit">Guardar estado</button></div></form>`);
  $('#statusForm').addEventListener('submit',async e=>{e.preventDefault(); const form=e.currentTarget; const status=new FormData(form).get('status'); await submitForm(form,async()=>{await request(`/workshops/${encodeURIComponent(workshop.id)}/status`,{method:'PATCH',body:JSON.stringify({status})});closeModal();await renderWorkshops();notify('Estado actualizado correctamente.');});});
}
$('#loginForm').addEventListener('submit', async event => {
  event.preventDefault(); const button=event.currentTarget.querySelector('[type="submit"]'); const errorBox=$('#loginError'); errorBox.hidden=true; button.disabled=true;
  try { const email=$('#email').value.trim(); const data=await request('/auth/login',{method:'POST',body:JSON.stringify({email,password:$('#password').value}),authenticated:false});
    if (!data?.token) throw new Error('El servidor no devolvió un token válido.');
    const claims=decodePayload(data.token); const role=getRole(data,claims); if (!['USER','ADMIN'].includes(role)) throw new Error('No pudimos identificar el rol de tu cuenta.');
    const exp=Number(claims.exp); const expiresIn=Number(data.expiresIn); const expiresAt=Number.isFinite(exp) && exp>0 ? exp*1000 : Number.isFinite(expiresIn) && expiresIn>0 ? Date.now()+expiresIn*1000 : 0;
    if (!expiresAt || expiresAt<=Date.now()) throw new Error('El token recibido no tiene una vigencia válida.');
    saveSession({token:data.token,role,name:String(data.name || data.nombre || email),email:String(data.email || email),expiresAt}); $('#password').value=''; showApp();
  } catch(error) { errorBox.textContent=error.message; errorBox.hidden=false; } finally { button.disabled=false; }
});
$('#togglePassword').addEventListener('click',()=>{const input=$('#password');const showing=input.type==='text';input.type=showing?'password':'text';$('#togglePassword').textContent=showing?'Mostrar':'Ocultar';$('#togglePassword').setAttribute('aria-label',showing?'Mostrar contraseña':'Ocultar contraseña');});
$('#logoutButton').addEventListener('click',()=>logout()); $('#closeModal').addEventListener('click',closeModal); $('#mobileMenu').addEventListener('click',()=>$('.sidebar').classList.toggle('open'));
document.addEventListener('keydown',e=>{if(e.key==='Escape')closeModal();});
document.addEventListener('submit',event=>{ if(event.target.id==='filterForm'){event.preventDefault();const form=new FormData(event.target);state.filters={status:String(form.get('status')),category:String(form.get('category'))};renderWorkshops();} });
document.addEventListener('click',async event=>{
  if(event.target.closest('[data-close]')){closeModal();return;}
  const nav=event.target.closest('[data-nav]');if(nav){await navigate(nav.dataset.nav);return;}
  const button=event.target.closest('[data-action]');if(!button)return;const {action,id}=button.dataset;const workshop=state.workshops.find(w=>String(w.id)===decodeURIComponent(id||''));
  if(action==='clear-filters'){state.filters={status:'',category:''};return renderWorkshops();}
  if(action==='create-workshop')return workshopForm(); if(action==='create-user')return userForm(); if(action==='details')return showDetails(id); if(action==='attendees')return showAttendees(id); if(action==='edit' && workshop)return workshopForm(workshop); if(action==='status' && workshop)return statusForm(workshop);
  if(action==='enroll' || action==='cancel'){
    if(action==='cancel' && !confirm('¿Quieres cancelar tu inscripción en este taller?')) return;
    button.disabled=true;
    try { await request(`/workshops/${id}/enroll`,{method:action==='enroll'?'POST':'DELETE'}); await navigate(action==='cancel'?'enrollments':'workshops'); notify(action==='enroll'?'Tu inscripción se realizó correctamente.':'Tu inscripción fue cancelada.'); }
    catch(error){ if(state.session)notify(error.message,'error'); button.disabled=false; }
  }
});
state.session=readSession();if(state.session && !isExpired(state.session) && ['ADMIN','USER'].includes(state.session.role) && state.session.token){scheduleSessionExpiry();showApp();}else if(state.session){logout('Tu sesión terminó. Inicia sesión nuevamente.');}
