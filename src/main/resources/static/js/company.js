const state = {
    user: JSON.parse(localStorage.getItem('crewova_company_user') || 'null'),
    projects: [],
    selectedProjectId: null,
    templates: [],
    freelancers: [],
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
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.toggle('active', b.dataset.view === name));
    document.querySelectorAll('#companyApp .view').forEach(v => v.classList.toggle('active', v.id === `view-${name}`));
    if (name === 'talent') renderTalent();
    if (name === 'analytics') loadAnalytics();
}

function renderAuthState() {
    const ok = state.user && (state.user.role === 'CLIENT' || state.user.role === 'ORGANIZATION');
    document.getElementById('companyAuthGate').classList.toggle('hidden', ok);
    document.getElementById('companyApp').classList.toggle('hidden', !ok);
    document.getElementById('companyNav').classList.toggle('hidden', !ok);
    document.getElementById('companyLogoutBtn').classList.toggle('hidden', !ok);
    document.getElementById('companyUserBadge').textContent = ok ? `${state.user.name} (${state.user.role})` : 'Not signed in';
    if (ok) loadDashboardData();
}

async function loadDashboardData() {
    const d = new Date();
    d.setDate(d.getDate() + 21);
    document.getElementById('projDeadline').value = d.toISOString().split('T')[0];
    await Promise.all([loadTemplates(), loadFreelancers(), loadProjects()]);
}

function init() {
    document.querySelectorAll('[data-auth-tab]').forEach(tab => {
        tab.addEventListener('click', () => {
            document.querySelectorAll('[data-auth-tab]').forEach(t => t.classList.remove('active'));
            tab.classList.add('active');
            const isReg = tab.dataset.authTab === 'register';
            document.getElementById('companyRegisterForm').classList.toggle('hidden', !isReg);
            document.getElementById('companyLoginForm').classList.toggle('hidden', isReg);
        });
    });
    document.getElementById('cDemoBtn').addEventListener('click', () => {
        document.getElementById('cLoginEmail').value = 'org@crewova.io';
        document.getElementById('cLoginPass').value = 'demo123';
    });
    document.getElementById('companyLoginForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const u = await api('/api/auth/login', {
                method: 'POST',
                body: JSON.stringify({ email: document.getElementById('cLoginEmail').value, password: document.getElementById('cLoginPass').value, portal: 'COMPANY' })
            });
            state.user = u;
            localStorage.setItem('crewova_company_user', JSON.stringify(u));
            renderAuthState();
            showToast(`Welcome, ${u.name}`);
        } catch (err) { showToast(err.message); }
    });
    document.getElementById('companyRegisterForm').addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
            const u = await api('/api/auth/register', {
                method: 'POST',
                body: JSON.stringify({
                    name: document.getElementById('cRegName').value,
                    email: document.getElementById('cRegEmail').value,
                    password: document.getElementById('cRegPass').value,
                    role: document.getElementById('cRegRole').value
                })
            });
            state.user = u;
            localStorage.setItem('crewova_company_user', JSON.stringify(u));
            renderAuthState();
            showToast(`Registered ${u.name}`);
        } catch (err) { showToast(err.message); }
    });
    document.getElementById('companyLogoutBtn').addEventListener('click', () => {
        localStorage.removeItem('crewova_company_user');
        state.user = null;
        if (state.chatTimer) clearInterval(state.chatTimer);
        renderAuthState();
    });
    document.querySelectorAll('#companyNav .nav-btn').forEach(b => b.addEventListener('click', () => switchView(b.dataset.view)));
    document.getElementById('newProjBtn').addEventListener('click', () => switchView('create'));
    document.getElementById('projTemplate').addEventListener('change', renderTemplatePreview);
    document.getElementById('createProjectForm').addEventListener('submit', handleCreateProject);
    document.getElementById('talentSearch').addEventListener('input', renderTalent);
    document.getElementById('talentLevelFilter').addEventListener('change', renderTalent);
    document.getElementById('refreshAnalyticsBtn').addEventListener('click', loadAnalytics);
    document.getElementById('closeTaskModalBtn').addEventListener('click', () => document.getElementById('taskModal').classList.add('hidden'));

    renderAuthState();
}

async function loadTemplates() {
    state.templates = await api('/api/templates');
    const sel = document.getElementById('projTemplate');
    sel.innerHTML = `<option value="">-- Smart Auto-Breakdown (Auto-Split Tasks) --</option>` +
        state.templates.map(t => `<option value="${t.id}">${t.name} (${t.tasks.length} tasks)</option>`).join('');
    renderTemplatePreview();
}

function renderTemplatePreview() {
    const tid = Number(document.getElementById('projTemplate').value);
    const tpl = state.templates.find(t => t.id === tid);
    document.getElementById('customSkillsGroup').classList.toggle('hidden', !!tpl);
    document.getElementById('templatePreviewBox').innerHTML = tpl
        ? `<div class="stat-box"><div class="label">${tpl.name}</div><div class="muted" style="font-size:0.82rem;">${tpl.tasks.map(t => `#${t.orderIndex} ${t.title} (${t.requiredSkill})`).join(' · ')}</div></div>`
        : `<div class="stat-box"><div class="label">Smart Auto-Breakdown</div><div class="muted" style="font-size:0.82rem;">Automatically splits your project into Design, Database, Backend, Frontend &amp; QA tasks with dependencies.</div></div>`;
}

async function loadFreelancers() { state.freelancers = await api('/api/freelancers'); }

async function loadProjects() {
    state.projects = await api('/api/projects');
    const list = document.getElementById('projectList');
    list.innerHTML = state.projects.length ? state.projects.map(p => `
        <div class="project-item ${state.selectedProjectId === p.id ? 'selected' : ''}" onclick="selectProject(${p.id})">
            <h4>${escapeHtml(p.title)}</h4>
            <div class="project-meta"><span class="badge ${statusBadgeClass(p.status)}">${p.status}</span><span>$${p.budget}</span></div>
        </div>`).join('') : '<div class="muted">No projects yet.</div>';
    if (!state.selectedProjectId && state.projects.length) await selectProject(state.projects[0].id);
    else if (state.selectedProjectId) await loadProjectDetail(state.selectedProjectId);
}

window.selectProject = async function(id) {
    state.selectedProjectId = id;
    await loadProjectDetail(id);
    const items = document.querySelectorAll('#projectList .project-item');
    state.projects.forEach((p, i) => items[i]?.classList.toggle('selected', p.id === id));
};

async function loadProjectDetail(id) {
    const [{ project, tasks, recoveryPlans, spofTaskCount, beginnerTaskCount }, applications] = await Promise.all([
        api(`/api/projects/${id}`),
        api(`/api/applications/project/${id}`)
    ]);
    const taskById = Object.fromEntries(tasks.map(t => [t.id, t]));
    const activeTeam = [...new Map(tasks.filter(t => t.assignedFreelancer).map(t => [t.assignedFreelancer.id, t.assignedFreelancer])).values()];
    const proposedPlans = recoveryPlans.filter(rp => rp.status === 'PROPOSED');

    document.getElementById('projectDetailPanel').innerHTML = `
        <div class="panel-header">
            <div><h2>${escapeHtml(project.title)}</h2><p class="muted">${escapeHtml(project.description || '')}</p></div>
            <div class="actions-row">
                <span class="badge badge-purple">${(project.paymentModel || 'HOURLY').replaceAll('_', ' ')}</span>
                <span class="badge ${statusBadgeClass(project.status)}">${project.status}</span>
                <button class="btn btn-outline btn-sm" onclick="openEditProjectModal(${project.id})">Edit</button>
                <button class="btn btn-danger btn-sm" onclick="deleteProject(${project.id})">Delete</button>
                ${project.status === 'RECOMMENDED' ? `<button class="btn btn-success btn-sm" onclick="approveProjectTeam(${project.id})">Approve Team</button>` : ''}
            </div>
        </div>
        <div class="summary-strip">
            <div class="stat-box"><div class="label">Budget / Est.</div><div class="value">$${project.budget} / $${project.estimatedCost || 0}</div></div>
            <div class="stat-box"><div class="label">Deadline</div><div class="value">${project.deadline}</div></div>
            <div class="stat-box"><div class="label">SPOF Risks</div><div class="value">${spofTaskCount} task(s)</div></div>
            <div class="stat-box"><div class="label">Accepted Members</div><div class="value">${tasks.filter(t => t.memberApprovalStatus === 'ACCEPTED').length}/${tasks.length}</div></div>
        </div>
        ${proposedPlans.map(p => renderRecoveryPlanCard(p)).join('')}
        ${renderApplicationsSection(applications, tasks)}
        <div class="panel-header" style="margin-top:1rem; margin-bottom:0.4rem;">
            <div class="actions-row">
                <h3>Tasks (${tasks.length})</h3>
                <button class="btn btn-primary btn-sm" onclick="openAddTaskModal(${project.id})">+ Add Task</button>
            </div>
            ${(project.status === 'ACTIVE' || project.status === 'RECOMMENDED' || project.status === 'RECOVERY_NEEDED') && activeTeam.length ? `
                <div class="actions-row">
                    <select id="withdrawSelect" style="font-size:0.78rem;">${activeTeam.map(m => `<option value="${m.id}">${escapeHtml(m.user.name)}</option>`).join('')}</select>
                    <button class="btn btn-outline btn-sm" onclick="simulateWithdrawal(${project.id})">Member Withdrawal</button>
                </div>` : ''}
        </div>
        <div class="task-list">
            ${tasks.map(t => {
                const dep = t.dependsOnTaskId ? taskById[t.dependsOnTaskId] : null;
                const fl = t.assignedFreelancer;
                return `
                <div class="task-card">
                    <div class="task-card-main">
                        <div>
                            <div class="task-title-row">
                                <strong>#${t.orderIndex} ${escapeHtml(t.title)}</strong>
                                ${t.singlePointOfFailure ? `<span class="badge badge-warning">SPOF</span>` : ''}
                            </div>
                            <div class="muted" style="font-size:0.78rem;">${escapeHtml(t.requiredSkill)} · $${t.estimatedCost || 0}</div>
                        </div>
                        <div class="task-assignee">
                            ${fl ? `${escapeHtml(fl.user.name)} <div style="margin-top:2px;"><span class="badge ${approvalBadgeClass(t.memberApprovalStatus)}">${(t.memberApprovalStatus || 'PENDING_MEMBER').replace('_', ' ')}</span></div>` : '<span class="badge badge-danger">Unassigned</span>'}
                        </div>
                        <div class="task-progress-col">
                            <div style="display:flex; justify-content:space-between; font-size:0.74rem;"><span class="badge ${statusBadgeClass(t.status)}">${t.status}</span><span>${t.progressPercent}%</span></div>
                            <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                        </div>
                        <div class="actions-row">
                            ${t.status === 'SUBMITTED' ? `<button class="btn btn-success btn-sm" onclick="openTaskApproveModal(${t.id}, '${escapeHtml(t.title)}')">Approve Work</button>` : ''}
                        </div>
                    </div>
                    <details class="expand-box">
                        <summary>Details &amp; Actions ▾</summary>
                        <div class="expand-body">
                            <div class="meta-pills">
                                <span class="badge badge-muted">Level: ${t.taskLevel}</span>
                                <span class="badge badge-muted">Size: ${t.capacitySize}</span>
                                <span class="badge badge-muted">${t.estimatedHours}h</span>
                                <span>Depends on: <strong>${dep ? `#${dep.orderIndex} ${escapeHtml(dep.title)}` : 'None'}</strong></span>
                            </div>
                            ${t.deliverableNotes ? `<div style="color:var(--success);">Deliverable: ${escapeHtml(t.deliverableNotes)}</div>` : ''}
                            <div class="actions-row">
                                ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openEditTaskModal(${t.id})">Edit</button>` : ''}
                                ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openReassignModal(${t.id}, '${escapeHtml(t.title)}', '${escapeHtml(t.requiredSkill)}')">Reassign</button>` : ''}
                                <button class="btn btn-danger btn-sm" onclick="deleteTask(${t.id})">Delete</button>
                            </div>
                        </div>
                    </details>
                </div>`;
            }).join('')}
        </div>
        <div class="chat-box">
            <div class="panel-header" style="margin-bottom:0.25rem;"><strong>Team Chat</strong><span class="muted" style="font-size:0.75rem;">Company &amp; Assigned Members</span></div>
            <div id="chatMessages" class="chat-messages"></div>
            <form onsubmit="sendChatMessage(event, ${project.id})" class="chat-form">
                <input type="text" id="chatInput" placeholder="Message your project team..." required>
                <button type="submit" class="btn btn-primary btn-sm">Send</button>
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
        </div>`).join('') : '<div class="muted" style="font-size:0.8rem;">No messages yet. Start the conversation!</div>';
    el.scrollTop = el.scrollHeight;
}

window.sendChatMessage = async function(e, projectId) {
    e.preventDefault();
    const input = document.getElementById('chatInput');
    await api(`/api/projects/${projectId}/chat`, { method: 'POST', body: JSON.stringify({ message: input.value }) });
    input.value = '';
    await loadChat(projectId);
};

function renderApplicationsSection(applications, tasks) {
    const pendingCount = applications.filter(a => a.status === 'PENDING').length;
    return `
        <div class="card" style="margin:0.85rem 0; padding:0.9rem;">
            <div class="panel-header" style="margin-bottom:0.35rem;">
                <strong>Incoming Member Requests / Applications (${pendingCount} pending)</strong>
                <span class="muted" style="font-size:0.76rem;">Accept or reject applicants</span>
            </div>
            ${applications.length === 0 ? `<div class="muted" style="font-size:0.82rem;">No applications received for this project yet.</div>` : `
                <details class="expand-box" ${pendingCount > 0 ? 'open' : ''}>
                    <summary>View Applicants (${applications.length}) ▾</summary>
                    <div class="expand-body">
                        ${applications.map(a => `
                            <div class="task-card" style="padding:0.65rem;">
                                <div class="task-card-main">
                                    <div>
                                        <strong>${escapeHtml(a.applicant.user.name)}</strong>
                                        <span class="badge badge-purple">${a.applicant.experienceLevel}</span>
                                        <span class="muted">★ ${a.applicant.rating} · Proposed $${a.proposedRate || a.applicant.hourlyRate}/hr</span>
                                        <div style="font-size:0.8rem; margin-top:2px;">"${escapeHtml(a.coverNote)}"</div>
                                        <div class="muted" style="font-size:0.75rem;">Skills: ${(a.applicant.skills || []).join(', ')}</div>
                                    </div>
                                    <div>
                                        <span class="badge ${a.status === 'ACCEPTED' ? 'badge-success' : (a.status === 'REJECTED' ? 'badge-danger' : 'badge-warning')}">${a.status}</span>
                                    </div>
                                    <div class="actions-row">
                                        ${a.status === 'PENDING' ? `
                                            <select id="appAssignTask-${a.id}" style="font-size:0.76rem;">
                                                ${tasks.map(t => `<option value="${t.id}" ${a.task?.id === t.id ? 'selected' : ''}>#${t.orderIndex} ${escapeHtml(t.title)}</option>`).join('')}
                                            </select>
                                            <button class="btn btn-success btn-sm" onclick="acceptApp(${a.id})">Accept &amp; Assign</button>
                                            <button class="btn btn-danger btn-sm" onclick="rejectApp(${a.id})">Reject</button>
                                        ` : ''}
                                    </div>
                                </div>
                            </div>
                        `).join('')}
                    </div>
                </details>
            `}
        </div>
    `;
}

window.acceptApp = async (appId) => {
    const sel = document.getElementById(`appAssignTask-${appId}`);
    const taskId = sel ? sel.value : null;
    await api(`/api/applications/${appId}/accept`, { method: 'POST', body: JSON.stringify({ taskId }) });
    showToast('Applicant accepted and assigned to task!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.rejectApp = async (appId) => {
    await api(`/api/applications/${appId}/reject`, { method: 'POST', body: JSON.stringify({ companyNote: 'Not selected for this role.' }) });
    showToast('Application rejected.');
    await loadProjects();
};

function renderRecoveryPlanCard(plan) {
    let items = [];
    try { items = JSON.parse(plan.reassignmentsJson || '[]'); } catch (e) {}
    return `
        <div class="recovery-card">
            <div class="panel-header" style="margin-bottom:0.35rem;">
                <div><span class="badge badge-warning">Recovery Plan</span> <strong>${plan.strategy.replaceAll('_', ' ')}</strong></div>
                <div class="actions-row">
                    <button class="btn btn-outline btn-sm" onclick="cancelRecoveryPlan(${plan.id})">Undo / Cancel</button>
                    <button class="btn btn-success btn-sm" onclick="approveRecoveryPlan(${plan.id})">Approve Plan</button>
                </div>
            </div>
            <p style="font-size:0.84rem;">Cost: <strong>$${plan.revisedTotalCost}</strong> (Saves $${plan.costSavingsVsManual}) · Finish: <strong>${plan.revisedCompletionDate}</strong> (${plan.daysSavedVsManual}d faster)</p>
            <details class="expand-box"><summary>Breakdown (${items.length}) ▾</summary><div class="expand-body">${items.map(it => `<div>${escapeHtml(it.taskTitle)}: ${escapeHtml(it.fromFreelancerName)} &rarr; <strong>${escapeHtml(it.toFreelancerName)}</strong> ($${it.newTaskCost})</div>`).join('')}</div></details>
        </div>`;
}

window.approveProjectTeam = async (id) => { await api(`/api/projects/${id}/approve-team`, { method: 'POST' }); showToast('Team activated!'); await loadProjects(); };
window.simulateWithdrawal = async (id) => {
    const sel = document.getElementById('withdrawSelect');
    if (!confirm(`Mark ${sel.options[sel.selectedIndex].text} as withdrawn?`)) return;
    await api(`/api/projects/${id}/withdraw/${sel.value}`, { method: 'POST' });
    showToast('Recovery plan generated!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};
window.cancelRecoveryPlan = async (pid) => { await api(`/api/projects/recovery-plans/${pid}/cancel`, { method: 'POST' }); showToast('Withdrawal cancelled!'); await Promise.all([loadProjects(), loadFreelancers()]); };
window.approveRecoveryPlan = async (pid) => { await api(`/api/projects/recovery-plans/${pid}/approve`, { method: 'POST' }); showToast('Recovery plan approved!'); await Promise.all([loadProjects(), loadFreelancers()]); };

window.openTaskApproveModal = (tid, title) => {
    document.getElementById('taskModalTitle').textContent = `Approve: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitTaskApproval(event, ${tid})" class="form-grid">
            <div class="form-group full"><label>Rating (1-5)</label><input type="number" id="appRate" min="1" max="5" value="5" required></div>
            <div class="form-group full"><label>Feedback</label><textarea id="appFeed" rows="2"></textarea></div>
            <div class="form-group full"><button type="submit" class="btn btn-success full-width">Approve &amp; Complete</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};
window.submitTaskApproval = async (e, tid) => {
    e.preventDefault();
    await api(`/api/projects/tasks/${tid}/approve`, { method: 'POST', body: JSON.stringify({ rating: Number(document.getElementById('appRate').value), feedback: document.getElementById('appFeed').value }) });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Deliverable approved!');
    await loadProjects();
};

window.openReassignModal = (tid, title, skill) => {
    const cands = state.freelancers.filter(f => f.availabilityStatus !== 'UNAVAILABLE');
    document.getElementById('taskModalTitle').textContent = `Reassign: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitReassign(event, ${tid})" class="form-grid">
            <div class="form-group full"><label>Skill: ${escapeHtml(skill)}</label><select id="reFlId">${cands.map(f => `<option value="${f.id}">${escapeHtml(f.user.name)} ($${f.hourlyRate}/hr · ${f.skills.join(', ')})</option>`).join('')}</select></div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Reassign (Member Must Accept)</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};
window.submitReassign = async (e, tid) => {
    e.preventDefault();
    await api(`/api/projects/tasks/${tid}/reassign/${document.getElementById('reFlId').value}`, { method: 'PUT' });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task reassigned (pending member acceptance)!');
    await loadProjects();
};

window.openEditProjectModal = async (pid) => {
    const { project: p } = await api(`/api/projects/${pid}`);
    document.getElementById('taskModalTitle').textContent = `Edit Project`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitEditProject(event, ${p.id})" class="form-grid">
            <div class="form-group full"><label>Title</label><input id="epT" value="${escapeHtml(p.title)}" required></div>
            <div class="form-group full"><label>Description</label><textarea id="epD" rows="2">${escapeHtml(p.description || '')}</textarea></div>
            <div class="form-group"><label>Budget</label><input type="number" id="epB" value="${p.budget}" required></div>
            <div class="form-group"><label>Deadline</label><input type="date" id="epL" value="${p.deadline}" required></div>
            <div class="form-group full">
                <label>Payment Model</label>
                <select id="epPm">
                    <option value="PER_TASK_FIXED" ${p.paymentModel === 'PER_TASK_FIXED' ? 'selected' : ''}>Per-Task Fixed</option>
                    <option value="PER_MONTH" ${p.paymentModel === 'PER_MONTH' ? 'selected' : ''}>Per-Month</option>
                    <option value="PER_PROJECT_DEADLINE" ${p.paymentModel === 'PER_PROJECT_DEADLINE' ? 'selected' : ''}>Per-Project Deadline</option>
                    <option value="HOURLY" ${p.paymentModel === 'HOURLY' ? 'selected' : ''}>Hourly</option>
                </select>
            </div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Save</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};
window.submitEditProject = async (e, pid) => {
    e.preventDefault();
    await api(`/api/projects/${pid}`, { method: 'PUT', body: JSON.stringify({ title: document.getElementById('epT').value, description: document.getElementById('epD').value, budget: Number(document.getElementById('epB').value), deadline: document.getElementById('epL').value, paymentModel: document.getElementById('epPm').value }) });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Project updated!');
    await loadProjects();
};
window.deleteProject = async (pid) => { if (!confirm('Delete project?')) return; await api(`/api/projects/${pid}`, { method: 'DELETE' }); state.selectedProjectId = null; showToast('Deleted!'); await loadProjects(); };

window.openAddTaskModal = async (pid) => {
    document.getElementById('taskModalTitle').textContent = 'Add Task';
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitAddTask(event, ${pid})" class="form-grid">
            <div class="form-group full"><label>Title</label><input id="ntT" required></div>
            <div class="form-group"><label>Skill</label><input id="ntS" value="Spring Boot" required></div>
            <div class="form-group"><label>Hours</label><input type="number" id="ntH" value="16" required></div>
            <div class="form-group"><label>Level</label><select id="ntLv"><option>LOW</option><option selected>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></div>
            <div class="form-group"><label>Size</label><select id="ntSz"><option>SMALL</option><option selected>MEDIUM</option><option>LARGE</option></select></div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Add Task</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};
window.submitAddTask = async (e, pid) => {
    e.preventDefault();
    await api(`/api/projects/${pid}/tasks`, { method: 'POST', body: JSON.stringify({ title: document.getElementById('ntT').value, requiredSkill: document.getElementById('ntS').value, estimatedHours: Number(document.getElementById('ntH').value), taskLevel: document.getElementById('ntLv').value, capacitySize: document.getElementById('ntSz').value }) });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task added!');
    await loadProjects();
};
window.openEditTaskModal = async (tid) => {
    const { tasks } = await api(`/api/projects/${state.selectedProjectId}`);
    const t = tasks.find(x => x.id === tid);
    document.getElementById('taskModalTitle').textContent = 'Edit Task';
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitEditTask(event, ${tid})" class="form-grid">
            <div class="form-group full"><label>Title</label><input id="etT" value="${escapeHtml(t.title)}" required></div>
            <div class="form-group"><label>Skill</label><input id="etS" value="${escapeHtml(t.requiredSkill)}" required></div>
            <div class="form-group"><label>Hours</label><input type="number" id="etH" value="${t.estimatedHours}" required></div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Save Task</button></div>
        </form>`;
    document.getElementById('taskModal').classList.remove('hidden');
};
window.submitEditTask = async (e, tid) => {
    e.preventDefault();
    await api(`/api/projects/tasks/${tid}`, { method: 'PUT', body: JSON.stringify({ title: document.getElementById('etT').value, requiredSkill: document.getElementById('etS').value, estimatedHours: Number(document.getElementById('etH').value) }) });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task updated!');
    await loadProjects();
};
window.deleteTask = async (tid) => { if (!confirm('Delete task?')) return; await api(`/api/projects/tasks/${tid}`, { method: 'DELETE' }); showToast('Task deleted!'); await loadProjects(); };

async function handleCreateProject(e) {
    e.preventDefault();
    const tid = document.getElementById('projTemplate').value;
    const checkedParts = Array.from(document.querySelectorAll('.scope-chk:checked')).map(c => c.value);
    const skillsRaw = document.getElementById('projSkills').value;
    const extraSkills = skillsRaw ? skillsRaw.split(',').map(s => s.trim()).filter(Boolean) : [];
    const requiredSkills = [...new Set([...checkedParts, ...extraSkills])];
    const detail = await api('/api/projects', {
        method: 'POST',
        body: JSON.stringify({
            clientId: state.user.id,
            title: document.getElementById('projTitle').value,
            description: document.getElementById('projDesc').value,
            templateId: tid ? Number(tid) : null,
            budget: Number(document.getElementById('projBudget').value),
            deadline: document.getElementById('projDeadline').value,
            paymentModel: document.getElementById('projPaymentModel').value,
            requiredSkills
        })
    });
    state.selectedProjectId = detail.project.id;
    showToast('Project created with Smart Team!');
    switchView('projects');
    await loadProjects();
}

function renderTalent() {
    const q = document.getElementById('talentSearch').value.toLowerCase();
    const lvl = document.getElementById('talentLevelFilter').value;
    const list = state.freelancers.filter(f => (!lvl || f.experienceLevel === lvl) && (!q || f.user.name.toLowerCase().includes(q) || f.skills.some(s => s.toLowerCase().includes(q))));
    document.getElementById('talentGrid').innerHTML = list.map(f => `
        <div class="talent-card">
            <div class="panel-header" style="margin-bottom:0.3rem;"><strong>${escapeHtml(f.user.name)}</strong><span class="badge ${f.availabilityStatus === 'AVAILABLE' ? 'badge-success' : 'badge-warning'}">${f.availabilityStatus === 'AVAILABLE' ? 'FREE' : f.availabilityStatus}</span></div>
            <div class="muted" style="font-size:0.82rem;">${escapeHtml(f.headline)}</div>
            <div class="project-meta" style="margin-top:0.5rem;"><span class="badge badge-purple">${f.experienceLevel}</span><strong>$${f.hourlyRate}/hr</strong></div>
            <details class="expand-box"><summary>Skills &amp; Rates ▾</summary><div class="expand-body"><div class="skill-chips">${f.skills.map(s => `<span class="chip">${escapeHtml(s)}</span>`).join('')}</div><div>Monthly: $${f.monthlyRate} · Project: $${f.projectRate}</div></div></details>
        </div>`).join('');
}

async function loadAnalytics() {
    const d = await api('/api/projects/analytics/evaluation');
    document.getElementById('analyticsKpis').innerHTML = `
        <div class="kpi-card"><div class="muted">Projects</div><div class="kpi-num">${d.totalProjects}</div></div>
        <div class="kpi-card"><div class="muted">Cost Saved</div><div class="kpi-num" style="color:var(--success);">$${d.totalCostSavedVsManual}</div></div>
        <div class="kpi-card"><div class="muted">Days Saved</div><div class="kpi-num">${d.totalDaysSavedVsManual}d</div></div>
        <div class="kpi-card"><div class="muted">SPOF Risks</div><div class="kpi-num" style="color:var(--warning);">${d.spofTasksIdentified}</div></div>`;
    document.getElementById('recoveryHistoryList').innerHTML = (d.recoveryPlans || []).map(rp => `<div class="stat-box" style="margin-top:0.5rem;"><strong>${rp.strategy}</strong> (${rp.status}) — ${escapeHtml(rp.summary)}</div>`).join('') || '<div class="muted">No recovery plans yet.</div>';
}

function approvalBadgeClass(st) { return st === 'ACCEPTED' ? 'badge-success' : (st === 'DECLINED' ? 'badge-danger' : 'badge-warning'); }
function statusBadgeClass(st) { return (st === 'ACTIVE' || st === 'APPROVED' || st === 'RECOVERED') ? 'badge-success' : (st === 'RECOVERY_NEEDED' || st === 'AT_RISK' ? 'badge-danger' : 'badge-primary'); }
function escapeHtml(s) { return !s ? '' : String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])); }

init();
