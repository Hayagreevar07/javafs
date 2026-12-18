const state = {
    user: JSON.parse(localStorage.getItem('crewova_employee_user') || 'null'),
    projects: [],
    selectedProjectId: null,
    chatTimer: null
};

async function api(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.user?.id) headers['X-User-Id'] = String(state.user.id);
    const res = await fetch(url, { headers, ...options });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || `Request failed (${res.status})`);
    return data;
}

function showToast(msg) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.classList.remove('hidden');
    setTimeout(() => t.classList.add('hidden'), 3200);
}

function switchView(name) {
    if (name !== 'projects' && state.chatTimer) { clearInterval(state.chatTimer); state.chatTimer = null; }
    document.querySelectorAll('#empNav .nav-btn').forEach(b => b.classList.toggle('active', b.dataset.view === name));
    document.querySelectorAll('#empApp .view').forEach(v => v.classList.toggle('active', v.id === `view-${name}`));
    if (name === 'mytasks') loadMyTasks();
    if (name === 'browse') loadBrowseAndApplications();
    if (name === 'projects') loadProjects();
    if (name === 'profile') loadProfile();
}

function renderAuthState() {
    const ok = state.user && state.user.role === 'FREELANCER';
    document.getElementById('empAuthGate').classList.toggle('hidden', ok);
    document.getElementById('empApp').classList.toggle('hidden', !ok);
    document.getElementById('empNav').classList.toggle('hidden', !ok);
    document.getElementById('empLogoutBtn').classList.toggle('hidden', !ok);
    document.getElementById('empUserBadge').textContent = ok ? `${state.user.name} (EMPLOYEE)` : 'Not signed in';
    if (ok) {
        loadMyTasks();
        loadProjects();
    }
}

function init() {
    document.querySelectorAll('[data-auth-tab]').forEach(tab => {
        tab.addEventListener('click', () => {
            document.querySelectorAll('[data-auth-tab]').forEach(t => t.classList.remove('active'));
            tab.classList.add('active');
            const isReg = tab.dataset.authTab === 'register';
            document.getElementById('empRegisterForm').classList.toggle('hidden', !isReg);
            document.getElementById('empLoginForm').classList.toggle('hidden', isReg);
        });
    });
    document.getElementById('eDemoBtn').addEventListener('click', () => {
        document.getElementById('eLoginEmail').value = 'maya@crewova.io';
        document.getElementById('eLoginPass').value = 'demo123';
    });
    document.getElementById('empLoginForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const u = await api('/api/auth/login', {
                method: 'POST',
                body: JSON.stringify({ email: document.getElementById('eLoginEmail').value, password: document.getElementById('eLoginPass').value, portal: 'EMPLOYEE' })
            });
            state.user = u;
            localStorage.setItem('crewova_employee_user', JSON.stringify(u));
            renderAuthState();
            showToast(`Welcome, ${u.name}`);
        } catch (err) { showToast(err.message); }
    });
    document.getElementById('empRegisterForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const u = await api('/api/auth/register', {
                method: 'POST',
                body: JSON.stringify({
                    name: document.getElementById('eRegName').value,
                    email: document.getElementById('eRegEmail').value,
                    password: document.getElementById('eRegPass').value,
                    role: 'FREELANCER',
                    experienceLevel: document.getElementById('eRegLevel').value,
                    hourlyRate: Number(document.getElementById('eRegHourly').value),
                    monthlyRate: Number(document.getElementById('eRegMonthly').value),
                    projectRate: Number(document.getElementById('eRegProj').value),
                    headline: document.getElementById('eRegHead').value,
                    skills: document.getElementById('eRegSkills').value.split(',').map(s => s.trim()).filter(Boolean)
                })
            });
            state.user = u;
            localStorage.setItem('crewova_employee_user', JSON.stringify(u));
            renderAuthState();
            showToast(`Registered ${u.name}`);
        } catch (err) { showToast(err.message); }
    });
    document.getElementById('empLogoutBtn').addEventListener('click', () => {
        localStorage.removeItem('crewova_employee_user');
        state.user = null;
        if (state.chatTimer) clearInterval(state.chatTimer);
        renderAuthState();
    });
    document.querySelectorAll('#empNav .nav-btn').forEach(b => b.addEventListener('click', () => switchView(b.dataset.view)));
    document.getElementById('refreshMyTasksBtn').addEventListener('click', loadMyTasks);
    document.getElementById('refreshBrowseBtn').addEventListener('click', loadBrowseAndApplications);
    document.getElementById('closeTaskModalBtn').addEventListener('click', () => document.getElementById('taskModal').classList.add('hidden'));

    renderAuthState();
}

async function loadMyTasks() {
    if (!state.user?.freelancerProfileId) return;
    const items = await api(`/api/projects/my-tasks/${state.user.freelancerProfileId}`);
    const box = document.getElementById('myTasksContainer');
    if (!items.length) {
        box.innerHTML = `<div class="card empty-state">No tasks assigned to you yet. Make sure your availability is set to <strong>FREE</strong> in My Profile!</div>`;
        return;
    }
    box.innerHTML = items.map(it => {
        const t = it.task;
        const pending = t.memberApprovalStatus === 'PENDING_MEMBER';
        return `
        <div class="task-card" style="${pending ? 'border: 1.5px solid var(--warning);' : ''}">
            <div class="task-card-main">
                <div>
                    <div class="task-title-row">
                        <strong>${escapeHtml(t.title)}</strong>
                        <span class="badge ${pending ? 'badge-warning' : 'badge-success'}">${t.memberApprovalStatus.replace('_', ' ')}</span>
                    </div>
                    <div class="muted" style="font-size:0.78rem;">Project: <strong>${escapeHtml(it.projectTitle)}</strong> · Due ${it.projectDeadline} · Est. $${t.estimatedCost || 0}</div>
                </div>
                <div class="task-progress-col">
                    <div style="display:flex; justify-content:space-between; font-size:0.74rem;"><span class="badge badge-primary">${t.status}</span><span>${t.progressPercent}%</span></div>
                    <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                </div>
                <div class="actions-row">
                    ${pending ? `
                        <button class="btn btn-success btn-sm" onclick="acceptMyTask(${t.id})">Accept Task</button>
                        <button class="btn btn-danger btn-sm" onclick="declineMyTask(${t.id})">Decline</button>
                    ` : (t.status !== 'APPROVED' && t.status !== 'AT_RISK' ? `<button class="btn btn-primary btn-sm" onclick="openUpdateModal(${t.id}, '${escapeHtml(t.title)}', ${t.progressPercent})">Update Progress</button>` : '')}
                    ${t.status !== 'APPROVED' && t.status !== 'AT_RISK' && it.projectStatus !== 'COMPLETED' ? `<button class="btn btn-danger btn-sm" onclick="withdrawFromProject(${it.projectId})">Withdraw</button>` : ''}
                    <button class="btn btn-outline btn-sm" onclick="openProjectView(${it.projectId})">Open Project &amp; Chat</button>
                </div>
            </div>
        </div>`;
    }).join('');
}

window.acceptMyTask = async (tid) => {
    await api(`/api/projects/tasks/${tid}/member-accept`, { method: 'POST' });
    showToast('Task accepted!');
    await Promise.all([loadMyTasks(), loadProjects()]);
};
window.declineMyTask = async (tid) => {
    if (!confirm('Decline this task? Crewova will automatically reassign it to another available member.')) return;
    await api(`/api/projects/tasks/${tid}/member-decline`, { method: 'POST' });
    showToast('Task declined and reassigned!');
    await Promise.all([loadMyTasks(), loadProjects()]);
};
window.withdrawFromProject = async (projectId) => {
    if (!state.user?.freelancerProfileId) return;
    if (!confirm('Withdraw from this project? Crewova will mark your unfinished tasks at risk and generate a recovery plan for the company.')) return;
    try {
        await api(`/api/projects/${projectId}/withdraw/${state.user.freelancerProfileId}`, { method: 'POST' });
        showToast('Withdrawn from project. Company has received a recovery plan.');
        await Promise.all([loadMyTasks(), loadProjects()]);
    } catch (err) {
        showToast(err.message);
    }
};

window.openProjectView = async (pid) => {
    state.selectedProjectId = pid;
    switchView('projects');
};

async function loadProjects() {
    state.projects = await api('/api/projects');
    const list = document.getElementById('projectList');
    list.innerHTML = state.projects.map(p => `
        <div class="project-item ${state.selectedProjectId === p.id ? 'selected' : ''}" onclick="selectProject(${p.id})">
            <h4>${escapeHtml(p.title)}</h4>
            <div class="project-meta"><span class="badge badge-primary">${p.status}</span><span>Due ${p.deadline}</span></div>
        </div>`).join('');
    if (!state.selectedProjectId && state.projects.length) await selectProject(state.projects[0].id);
    else if (state.selectedProjectId) await loadProjectDetail(state.selectedProjectId);
}

window.selectProject = async (id) => {
    state.selectedProjectId = id;
    await loadProjectDetail(id);
    const items = document.querySelectorAll('#projectList .project-item');
    state.projects.forEach((p, i) => items[i]?.classList.toggle('selected', p.id === id));
};

async function loadProjectDetail(id) {
    const { project, tasks } = await api(`/api/projects/${id}`);
    const taskById = Object.fromEntries(tasks.map(t => [t.id, t]));
    const hasMyUnfinished = project.status !== 'COMPLETED' && tasks.some(t =>
        t.assignedFreelancer?.id === state.user?.freelancerProfileId && t.status !== 'APPROVED' && t.status !== 'AT_RISK');
    document.getElementById('projectDetailPanel').innerHTML = `
        <div class="panel-header">
            <div><h2>${escapeHtml(project.title)}</h2><p class="muted">${escapeHtml(project.description || '')}</p></div>
            <div class="actions-row">
                <span class="badge badge-purple">${(project.paymentModel || 'HOURLY').replaceAll('_', ' ')}</span>
                ${hasMyUnfinished ? `<button class="btn btn-danger btn-sm" onclick="withdrawFromProject(${project.id})">Withdraw from Project</button>` : ''}
            </div>
        </div>
        <div class="summary-strip">
            <div class="stat-box"><div class="label">Deadline</div><div class="value">${project.deadline}</div></div>
            <div class="stat-box"><div class="label">Est. Finish</div><div class="value">${project.estimatedCompletionDate || '-'}</div></div>
            <div class="stat-box"><div class="label">Status</div><div class="value">${project.status}</div></div>
        </div>
        <h3>Project Tasks &amp; Dependencies</h3>
        <div class="task-list">
            ${tasks.map(t => {
                const isMine = t.assignedFreelancer?.id === state.user?.freelancerProfileId;
                const dep = t.dependsOnTaskId ? taskById[t.dependsOnTaskId] : null;
                return `
                <div class="task-card" style="${isMine ? 'border-left:3px solid var(--success);' : ''}">
                    <div class="task-card-main">
                        <div>
                            <div class="task-title-row">
                                <strong>#${t.orderIndex} ${escapeHtml(t.title)}</strong>
                                ${isMine ? `<span class="badge badge-success">Your Task</span>` : ''}
                            </div>
                            <div class="muted" style="font-size:0.78rem;">${escapeHtml(t.requiredSkill)} · ${t.assignedFreelancer ? escapeHtml(t.assignedFreelancer.user.name) : 'Unassigned'}</div>
                        </div>
                        <div class="task-progress-col">
                            <div style="display:flex; justify-content:space-between; font-size:0.74rem;"><span class="badge badge-primary">${t.status}</span><span>${t.progressPercent}%</span></div>
                            <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                        </div>
                        <div class="actions-row">
                            ${isMine && t.memberApprovalStatus === 'PENDING_MEMBER' ? `<button class="btn btn-success btn-sm" onclick="acceptMyTask(${t.id})">Accept</button>` : ''}
                            ${isMine && t.status !== 'APPROVED' && t.status !== 'AT_RISK' ? `<button class="btn btn-outline btn-sm" onclick="openUpdateModal(${t.id}, '${escapeHtml(t.title)}', ${t.progressPercent})">Update</button>` : ''}
                            ${isMine && t.status !== 'APPROVED' && t.status !== 'AT_RISK' && project.status !== 'COMPLETED' ? `<button class="btn btn-danger btn-sm" onclick="withdrawFromProject(${project.id})">Withdraw</button>` : ''}
                        </div>
                    </div>
                    <details class="expand-box">
                        <summary>Task Details ▾</summary>
                        <div class="expand-body">
                            <div>Level: <strong>${t.taskLevel}</strong> · Size: <strong>${t.capacitySize}</strong> · ${t.estimatedHours}h · Depends on: <strong>${dep ? `#${dep.orderIndex} ${escapeHtml(dep.title)}` : 'None'}</strong></div>
                            ${t.description ? `<div>${escapeHtml(t.description)}</div>` : ''}
                        </div>
                    </details>
                </div>`;
            }).join('')}
        </div>
        <div class="chat-box">
            <div class="panel-header" style="margin-bottom:0.25rem;"><strong>Team Chat</strong><span class="muted" style="font-size:0.75rem;">Direct with Company &amp; Team</span></div>
            <div id="chatMessages" class="chat-messages"></div>
            <form onsubmit="sendChatMessage(event, ${project.id})" class="chat-form">
                <input type="text" id="chatInput" placeholder="Write a message to the team..." required>
                <button type="submit" class="btn btn-success btn-sm">Send</button>
            </form>
        </div>
    `;
    await loadChat(project.id);
    if (state.chatTimer) clearInterval(state.chatTimer);
    state.chatTimer = setInterval(() => loadChat(project.id), 5000);
}

async function loadChat(projectId) {
    const el = document.getElementById('chatMessages');
    if (!el) return;
    const msgs = await api(`/api/projects/${projectId}/chat`);
    el.innerHTML = msgs.length ? msgs.map(m => `
        <div class="chat-msg ${m.senderId === state.user?.id ? 'mine' : ''}">
            <div class="chat-msg-head"><strong>${escapeHtml(m.senderName)} (${m.senderRole})</strong><span>${m.sentAt.slice(11,16)}</span></div>
            <div>${escapeHtml(m.message)}</div>
        </div>`).join('') : '<div class="muted" style="font-size:0.8rem;">No messages yet. Say hello!</div>';
    el.scrollTop = el.scrollHeight;
}

window.sendChatMessage = async (e, projectId) => {
    e.preventDefault();
    const input = document.getElementById('chatInput');
    await api(`/api/projects/${projectId}/chat`, { method: 'POST', body: JSON.stringify({ message: input.value }) });
    input.value = '';
    await loadChat(projectId);
};

window.openUpdateModal = (tid, title, progress) => {
    document.getElementById('taskModalTitle').textContent = `Update: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitProg(event, ${tid}, false)" class="form-grid">
            <div class="form-group full"><label>Progress: <span id="pVal">${progress}</span>%</label><input type="range" id="pIn" min="0" max="100" value="${progress}" oninput="document.getElementById('pVal').textContent=this.value"></div>
            <div class="form-group full"><label>Deliverable Notes</label><textarea id="pNotes" rows="3"></textarea></div>
            <div class="form-group full actions-row">
                <button type="submit" class="btn btn-primary">Save</button>
                <button type="button" class="btn btn-success" onclick="submitProg(event, ${tid}, true)">Submit for Approval</button>
            </div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitProg = async (e, tid, submit) => {
    e.preventDefault();
    await api(`/api/projects/tasks/${tid}/progress`, { method: 'PUT', body: JSON.stringify({ progressPercent: Number(document.getElementById('pIn').value), deliverableNotes: document.getElementById('pNotes').value, submitForApproval: submit }) });
    document.getElementById('taskModal').classList.add('hidden');
    showToast(submit ? 'Submitted for approval!' : 'Progress saved!');
    await Promise.all([loadMyTasks(), loadProjects()]);
};

async function loadBrowseAndApplications() {
    const [projects, myApps] = await Promise.all([
        api('/api/projects'),
        state.user?.freelancerProfileId ? api(`/api/applications/my/${state.user.freelancerProfileId}`) : Promise.resolve([])
    ]);
    const pendingProjIds = new Set(myApps.filter(a => a.status === 'PENDING').map(a => a.project.id));
    document.getElementById('browseProjectsGrid').innerHTML = projects.map(p => `
        <div class="talent-card">
            <div class="panel-header" style="margin-bottom:0.3rem;">
                <strong>${escapeHtml(p.title)}</strong>
                <span class="badge badge-primary">${p.status}</span>
            </div>
            <div class="muted" style="font-size:0.8rem;">${escapeHtml((p.description || '').slice(0, 95))}${(p.description || '').length > 95 ? '...' : ''}</div>
            <div class="skill-chips">${(p.requiredSkills || []).map(s => `<span class="chip">${escapeHtml(s)}</span>`).join('')}</div>
            <div class="project-meta" style="margin-top:0.5rem;">
                <span>Budget: <strong>$${p.budget}</strong> · ${(p.paymentModel || 'HOURLY').replaceAll('_', ' ')}</span>
                <span>Due ${p.deadline}</span>
            </div>
            <div style="margin-top:0.75rem;">
                ${pendingProjIds.has(p.id)
                    ? `<span class="badge badge-warning">Request Sent (Pending)</span>`
                    : `<button class="btn btn-success btn-sm full-width" onclick="openApplyModal(${p.id}, '${escapeHtml(p.title)}')">Apply / Request to Join</button>`}
            </div>
        </div>
    `).join('') || '<div class="muted">No open projects yet.</div>';

    document.getElementById('myApplicationsList').innerHTML = myApps.length ? myApps.map(a => `
        <div class="task-card">
            <div class="task-card-main">
                <div>
                    <strong>${escapeHtml(a.project.title)}</strong>
                    ${a.task ? `<span class="muted"> · Task: ${escapeHtml(a.task.title)}</span>` : ''}
                    <div class="muted" style="font-size:0.78rem;">Pitch: "${escapeHtml(a.coverNote)}" · Proposed: $${a.proposedRate || '-'}/hr</div>
                    ${a.companyNote ? `<div style="font-size:0.78rem; color:var(--primary);">Company Note: ${escapeHtml(a.companyNote)}</div>` : ''}
                </div>
                <span class="badge ${a.status === 'ACCEPTED' ? 'badge-success' : (a.status === 'REJECTED' ? 'badge-danger' : 'badge-warning')}">${a.status}</span>
            </div>
        </div>`).join('') : '<div class="muted">You have not applied to any projects yet.</div>';
}

window.openApplyModal = async (projectId, title) => {
    const detail = await api(`/api/projects/${projectId}`);
    document.getElementById('taskModalTitle').textContent = `Apply to: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitApplication(event, ${projectId})" class="form-grid">
            <div class="form-group full">
                <label>Preferred Task (optional)</label>
                <select id="appTaskId">
                    <option value="">Any suitable task on this project</option>
                    ${detail.tasks.map(t => `<option value="${t.id}">#${t.orderIndex} ${escapeHtml(t.title)} (${escapeHtml(t.requiredSkill)})</option>`).join('')}
                </select>
            </div>
            <div class="form-group full">
                <label>Proposed Rate ($/hr)</label>
                <input type="number" id="appRate" min="10" placeholder="Leave blank to use profile rate">
            </div>
            <div class="form-group full">
                <label>Cover Note / Why should the company pick you?</label>
                <textarea id="appCover" rows="3" required placeholder="I have strong experience in this stack and can deliver before the deadline..."></textarea>
            </div>
            <div class="form-group full"><button type="submit" class="btn btn-success full-width">Submit Request</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitApplication = async (e, projectId) => {
    e.preventDefault();
    try {
        await api(`/api/applications/project/${projectId}`, {
            method: 'POST',
            body: JSON.stringify({
                freelancerId: state.user.freelancerProfileId,
                taskId: document.getElementById('appTaskId').value || null,
                proposedRate: document.getElementById('appRate').value || null,
                coverNote: document.getElementById('appCover').value
            })
        });
        document.getElementById('taskModal').classList.add('hidden');
        showToast('Application sent to company!');
        await loadBrowseAndApplications();
    } catch (err) { showToast(err.message); }
};

async function loadProfile() {
    const fp = await api(`/api/freelancers/by-user/${state.user.id}`);
    document.getElementById('profileContainer').innerHTML = `
        <div class="panel-header">
            <div><h2>${escapeHtml(fp.user.name)}</h2><p class="muted">${fp.experienceLevel} · ★ ${fp.rating}</p></div>
            <span class="badge ${fp.availabilityStatus === 'AVAILABLE' ? 'badge-success' : 'badge-warning'}">${fp.availabilityStatus === 'AVAILABLE' ? 'FREE' : fp.availabilityStatus}</span>
        </div>
        <div class="stat-box" style="margin-bottom:1rem;">
            <div class="label">Availability Status</div>
            <div class="actions-row" style="margin-top:0.5rem;">
                <button class="btn ${fp.availabilityStatus === 'AVAILABLE' ? 'btn-success' : 'btn-outline'}" onclick="setAvail(${fp.id}, 'AVAILABLE')">FREE</button>
                <button class="btn ${fp.availabilityStatus === 'BUSY' ? 'btn-warning' : 'btn-outline'}" onclick="setAvail(${fp.id}, 'BUSY')">BUSY</button>
                <button class="btn ${fp.availabilityStatus === 'UNAVAILABLE' ? 'btn-danger' : 'btn-outline'}" onclick="setAvail(${fp.id}, 'UNAVAILABLE')">UNAVAILABLE</button>
            </div>
        </div>
        <form onsubmit="saveProfile(event, ${fp.id})" class="form-grid">
            <div class="form-group full"><label>Headline</label><input id="pfH" value="${escapeHtml(fp.headline)}" required></div>
            <div class="form-group"><label>Hourly ($)</label><input type="number" id="pfHr" value="${fp.hourlyRate}" required></div>
            <div class="form-group"><label>Monthly ($)</label><input type="number" id="pfMo" value="${fp.monthlyRate}" required></div>
            <div class="form-group"><label>Project ($)</label><input type="number" id="pfPr" value="${fp.projectRate}" required></div>
            <div class="form-group"><label>Capacity (hrs)</label><input type="number" id="pfCap" value="${fp.weeklyCapacityHours}" required></div>
            <div class="form-group full"><label>Skills</label><input id="pfSk" value="${escapeHtml((fp.skills || []).join(', '))}" required></div>
            <div class="form-group full"><button type="submit" class="btn btn-primary">Save Profile</button></div>
        </form>`;
}

window.setAvail = async (id, st) => { await api(`/api/freelancers/${id}/availability`, { method: 'PUT', body: JSON.stringify({ availabilityStatus: st }) }); showToast(`Status: ${st}`); await loadProfile(); };
window.saveProfile = async (e, id) => {
    e.preventDefault();
    await api(`/api/freelancers/${id}`, { method: 'PUT', body: JSON.stringify({ headline: document.getElementById('pfH').value, hourlyRate: Number(document.getElementById('pfHr').value), monthlyRate: Number(document.getElementById('pfMo').value), projectRate: Number(document.getElementById('pfPr').value), weeklyCapacityHours: Number(document.getElementById('pfCap').value), skills: document.getElementById('pfSk').value.split(',').map(s => s.trim()).filter(Boolean) }) });
    showToast('Profile saved!');
    await loadProfile();
};

function escapeHtml(s) { return !s ? '' : String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])); }

init();
