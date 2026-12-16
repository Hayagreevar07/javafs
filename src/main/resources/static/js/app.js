const state = {
    users: [],
    currentUser: null,
    projects: [],
    selectedProjectId: null,
    templates: [],
    freelancers: [],
    activePortal: 'COMPANY',
    myTasksOnly: false
};

async function api(url, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.currentUser?.id) {
        headers['X-User-Id'] = String(state.currentUser.id);
    }
    const res = await fetch(url, {
        headers,
        ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
}

function isClientOrOrg() {
    return state.currentUser && (state.currentUser.role === 'CLIENT' || state.currentUser.role === 'ORGANIZATION');
}

function updateRoleUI() {
    const badge = document.getElementById('activeRoleBadge');
    const role = state.currentUser?.role || 'GUEST';
    badge.textContent = role;
    badge.className = `badge ${role === 'ORGANIZATION' ? 'badge-purple' : (role === 'CLIENT' ? 'badge-primary' : 'badge-success')}`;
    document.getElementById('navPostProjectBtn').classList.toggle('hidden', !isClientOrOrg());
    document.getElementById('newProjectShortcutBtn').classList.toggle('hidden', !isClientOrOrg());
}

function showToast(msg) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.classList.remove('hidden');
    setTimeout(() => t.classList.add('hidden'), 3400);
}

function switchView(viewName) {
    document.querySelectorAll('.nav-btn').forEach(b => b.classList.toggle('active', b.dataset.view === viewName));
    document.querySelectorAll('.view').forEach(v => v.classList.toggle('active', v.id === `view-${viewName}`));
    if (viewName === 'talent') loadTalent();
    if (viewName === 'analytics') loadAnalytics();
    if (viewName === 'profile') loadProfileView();
}

async function init() {
    // Default deadline +21 days
    const d = new Date();
    d.setDate(d.getDate() + 21);
    document.getElementById('projDeadline').value = d.toISOString().split('T')[0];

    await Promise.all([loadUsers(), loadTemplates(), loadFreelancers(), loadProjects()]);
    bindEvents();
}

function bindEvents() {
    document.querySelectorAll('.nav-btn').forEach(btn => {
        btn.addEventListener('click', () => switchView(btn.dataset.view));
    });
    document.getElementById('newProjectShortcutBtn').addEventListener('click', () => switchView('create'));
    document.getElementById('quickUserSelect').addEventListener('change', (e) => {
        const uid = Number(e.target.value);
        state.currentUser = state.users.find(u => u.id === uid) || null;
        updateRoleUI();
        showToast(`Active user: ${state.currentUser?.name || 'Guest'} (${state.currentUser?.role || ''})`);
        if (state.selectedProjectId) loadProjectDetail(state.selectedProjectId);
        if (document.getElementById('view-profile').classList.contains('active')) loadProfileView();
    });

    document.getElementById('projTemplate').addEventListener('change', renderTemplatePreview);
    document.getElementById('createProjectForm').addEventListener('submit', handleCreateProject);
    document.getElementById('talentSearch').addEventListener('input', renderTalentGrid);
    document.getElementById('talentLevelFilter').addEventListener('change', renderTalentGrid);
    document.getElementById('refreshAnalyticsBtn').addEventListener('click', loadAnalytics);

    // Auth Modal (Separate Company & Employee Portals)
    const authModal = document.getElementById('authModal');
    function openPortalModal(portal) {
        state.activePortal = portal;
        document.querySelectorAll('[data-portal]').forEach(p => p.classList.toggle('active', p.dataset.portal === portal));
        document.getElementById('authModalTitle').textContent = portal === 'COMPANY' ? 'Company / Organization Portal' : 'Employee / Member Portal';
        document.getElementById('loginEmail').placeholder = portal === 'COMPANY' ? 'org@crewova.io' : 'maya@crewova.io';
        const regRole = document.getElementById('regRole');
        regRole.value = portal === 'COMPANY' ? 'ORGANIZATION' : 'FREELANCER';
        document.getElementById('freelancerRegFields').classList.toggle('hidden', regRole.value !== 'FREELANCER');
        authModal.classList.remove('hidden');
    }
    document.getElementById('openCompanyLoginBtn').addEventListener('click', () => openPortalModal('COMPANY'));
    document.getElementById('openEmployeeLoginBtn').addEventListener('click', () => openPortalModal('EMPLOYEE'));
    document.getElementById('closeAuthModalBtn').addEventListener('click', () => authModal.classList.add('hidden'));
    document.querySelectorAll('[data-portal]').forEach(tab => {
        tab.addEventListener('click', () => openPortalModal(tab.dataset.portal));
    });
    document.getElementById('fillDemoCredsBtn').addEventListener('click', () => {
        document.getElementById('loginEmail').value = state.activePortal === 'COMPANY' ? 'org@crewova.io' : 'maya@crewova.io';
        document.getElementById('loginPass').value = 'demo123';
    });
    document.querySelectorAll('[data-auth-tab]').forEach(tab => {
        tab.addEventListener('click', () => {
            document.querySelectorAll('[data-auth-tab]').forEach(t => t.classList.remove('active'));
            tab.classList.add('active');
            const isReg = tab.dataset.authTab === 'register';
            document.getElementById('registerForm').classList.toggle('hidden', !isReg);
            document.getElementById('loginForm').classList.toggle('hidden', isReg);
        });
    });
    document.getElementById('regRole').addEventListener('change', (e) => {
        document.getElementById('freelancerRegFields').classList.toggle('hidden', e.target.value !== 'FREELANCER');
    });
    document.getElementById('registerForm').addEventListener('submit', handleRegister);
    document.getElementById('loginForm').addEventListener('submit', handleLogin);
    document.getElementById('closeTaskModalBtn').addEventListener('click', () => {
        document.getElementById('taskModal').classList.add('hidden');
    });
}

async function loadUsers() {
    state.users = await api('/api/auth/users');
    const sel = document.getElementById('quickUserSelect');
    sel.innerHTML = state.users.map(u =>
        `<option value="${u.id}">${u.name} (${u.role})</option>`
    ).join('');
    if (!state.currentUser && state.users.length > 0) {
        state.currentUser = state.users[0];
    }
    if (state.currentUser) sel.value = state.currentUser.id;
    updateRoleUI();
}

async function loadTemplates() {
    state.templates = await api('/api/templates');
    const sel = document.getElementById('projTemplate');
    sel.innerHTML = `<option value="">-- Smart Auto-Breakdown (Auto-Split Tasks) --</option>` +
        state.templates.map(t => `<option value="${t.id}">${t.name} (${t.tasks.length} tasks)</option>`).join('');
    if (state.templates.length > 0) {
        sel.value = state.templates[0].id;
    }
    renderTemplatePreview();
}

function renderTemplatePreview() {
    const tid = Number(document.getElementById('projTemplate').value);
    const tpl = state.templates.find(t => t.id === tid);
    const box = document.getElementById('templatePreviewBox');
    document.getElementById('customSkillsGroup').classList.toggle('hidden', !!tpl);
    if (!tpl) {
        box.innerHTML = `<div class="stat-box"><div class="label">Smart Auto-Breakdown Mode</div><p class="muted" style="margin-top:0.25rem; font-size:0.84rem;">Crewova will automatically analyze your project title, description, deadline, and skills to break it into phased tasks (Design, Database, Backend, Frontend, QA) with dependencies and auto-assign the optimal team.</p></div>`;
        return;
    }
    box.innerHTML = `
        <div class="stat-box">
            <div class="label">Template Task Breakdown (${tpl.category})</div>
            <div style="margin-top:0.4rem; display:flex; flex-direction:column; gap:0.3rem;">
                ${tpl.tasks.map(t => `
                    <div style="font-size:0.84rem;">
                        <strong>#${t.orderIndex} ${t.title}</strong>
                        <span class="badge badge-primary">${t.requiredSkill}</span>
                        <span class="badge badge-muted">Level: ${t.taskLevel}</span>
                        <span class="badge badge-muted">Size: ${t.capacitySize}</span>
                        <span class="muted">(${t.estimatedHours}h${t.dependsOnOrderIndex ? `, depends on #${t.dependsOnOrderIndex}` : ''}${t.beginnerFriendly ? ', Beginner-friendly' : ''})</span>
                    </div>
                `).join('')}
            </div>
        </div>`;
}

async function loadFreelancers() {
    state.freelancers = await api('/api/freelancers');
}

async function loadProjects() {
    state.projects = await api('/api/projects');
    const list = document.getElementById('projectList');
    if (state.projects.length === 0) {
        list.innerHTML = `<div class="muted">No projects yet. Create one!</div>`;
        return;
    }
    list.innerHTML = state.projects.map(p => `
        <div class="project-item ${state.selectedProjectId === p.id ? 'selected' : ''}" onclick="selectProject(${p.id})">
            <h4>${escapeHtml(p.title)}</h4>
            <div class="project-meta">
                <span class="badge ${statusBadgeClass(p.status)}">${p.status}</span>
                <span>$${p.budget}</span>
            </div>
        </div>
    `).join('');

    if (!state.selectedProjectId && state.projects.length > 0) {
        await selectProject(state.projects[0].id);
    } else if (state.selectedProjectId) {
        await loadProjectDetail(state.selectedProjectId);
    }
}

window.selectProject = async function(id) {
    state.selectedProjectId = id;
    document.querySelectorAll('.project-item').forEach(el => el.classList.remove('selected'));
    await loadProjectDetail(id);
    // Re-highlight selected item
    const items = document.querySelectorAll('.project-item');
    state.projects.forEach((p, idx) => {
        if (p.id === id && items[idx]) items[idx].classList.add('selected');
    });
};

async function loadProjectDetail(id) {
    const detail = await api(`/api/projects/${id}`);
    const { project, tasks, recoveryPlans, spofTaskCount, beginnerTaskCount } = detail;
    const panel = document.getElementById('projectDetailPanel');

    const taskById = Object.fromEntries(tasks.map(t => [t.id, t]));
    const activeTeam = [];
    const seenIds = new Set();
    tasks.forEach(t => {
        if (t.assignedFreelancer && !seenIds.has(t.assignedFreelancer.id)) {
            seenIds.add(t.assignedFreelancer.id);
            activeTeam.push(t.assignedFreelancer);
        }
    });

    const proposedPlan = recoveryPlans.find(rp => rp.status === 'PROPOSED');

    panel.innerHTML = `
        <div class="panel-header">
            <div>
                <h2>${escapeHtml(project.title)}</h2>
                <p class="muted">${escapeHtml(project.description || '')}</p>
            </div>
            <div class="actions-row">
                <span class="badge badge-purple">${(project.paymentModel || 'HOURLY').replaceAll('_', ' ')}</span>
                <span class="badge ${statusBadgeClass(project.status)}">${project.status}</span>
                ${isClientOrOrg() ? `<button class="btn btn-outline btn-sm" onclick="openEditProjectModal(${project.id})">Edit</button>` : ''}
                ${isClientOrOrg() ? `<button class="btn btn-danger btn-sm" onclick="deleteProject(${project.id})">Delete</button>` : ''}
                ${project.status === 'RECOMMENDED' && isClientOrOrg()
                    ? `<button class="btn btn-success" onclick="approveProjectTeam(${project.id})">Approve Recommended Team</button>`
                    : ''}
            </div>
        </div>

        <div class="summary-strip">
            <div class="stat-box"><div class="label">Budget / Est.</div><div class="value">$${project.budget} / $${project.estimatedCost || 0}</div></div>
            <div class="stat-box"><div class="label">Deadline</div><div class="value">${project.deadline}</div></div>
            <div class="stat-box"><div class="label">SPOF Risks</div><div class="value" style="color:${spofTaskCount > 0 ? 'var(--warning)' : 'var(--success)'};">${spofTaskCount} task(s)</div></div>
            <div class="stat-box"><div class="label">Beginner Tasks</div><div class="value" style="color:var(--purple);">${beginnerTaskCount}</div></div>
        </div>

        ${proposedPlan ? renderRecoveryPlanCard(proposedPlan) : ''}

        <div style="margin-top:1rem;">
            <div class="panel-header" style="margin-bottom:0.4rem;">
                <div class="actions-row">
                    <h3>Tasks (${tasks.length})</h3>
                    ${isClientOrOrg() ? `<button class="btn btn-primary btn-sm" onclick="openAddTaskModal(${project.id})">+ Add Task</button>` : ''}
                    ${state.currentUser?.role === 'FREELANCER' ? `<button class="btn ${state.myTasksOnly ? 'btn-primary' : 'btn-outline'} btn-sm" onclick="toggleMyTasksFilter()">${state.myTasksOnly ? 'Showing: My Tasks' : 'Filter: My Tasks'}</button>` : ''}
                </div>
                ${project.status === 'ACTIVE' && activeTeam.length > 0 ? `
                    <div class="actions-row">
                        <select id="withdrawSelect" style="font-size:0.78rem;">
                            ${activeTeam.map(m => `<option value="${m.id}">${escapeHtml(m.user.name)}</option>`).join('')}
                        </select>
                        <button class="btn btn-outline btn-sm" onclick="simulateWithdrawal(${project.id})">Member Withdrawal</button>
                    </div>
                ` : ''}
            </div>
            <div class="task-list">
                ${tasks.filter(t => !state.myTasksOnly || (state.currentUser?.freelancerProfileId && t.assignedFreelancer?.id === state.currentUser.freelancerProfileId)).map(t => {
                    const dep = t.dependsOnTaskId ? taskById[t.dependsOnTaskId] : null;
                    const fl = t.assignedFreelancer;
                    const isMine = state.currentUser?.freelancerProfileId && fl?.id === state.currentUser.freelancerProfileId;
                    return `
                    <div class="task-card" style="${isMine ? 'border-left: 3px solid var(--primary);' : ''}">
                        <div class="task-card-main">
                            <div>
                                <div class="task-title-row">
                                    <strong>#${t.orderIndex} ${escapeHtml(t.title)}</strong>
                                    ${isMine ? `<span class="badge badge-primary">Your Task</span>` : ''}
                                    ${t.singlePointOfFailure ? `<span class="badge badge-warning">SPOF</span>` : ''}
                                </div>
                                <div class="muted" style="font-size:0.78rem;">${escapeHtml(t.requiredSkill)} · $${t.estimatedCost || 0}</div>
                            </div>
                            <div class="task-assignee">
                                ${fl ? escapeHtml(fl.user.name) : '<span class="badge badge-danger">Unassigned</span>'}
                            </div>
                            <div class="task-progress-col">
                                <div style="display:flex; justify-content:space-between; font-size:0.74rem;">
                                    <span class="badge ${statusBadgeClass(t.status)}">${t.status}</span>
                                    <span class="muted">${t.progressPercent}%</span>
                                </div>
                                <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                            </div>
                            <div class="actions-row">
                                ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openTaskUpdateModal(${t.id}, '${escapeHtml(t.title)}', ${t.progressPercent})">Update</button>` : ''}
                                ${t.status === 'SUBMITTED' && isClientOrOrg() ? `<button class="btn btn-success btn-sm" onclick="openTaskApproveModal(${t.id}, '${escapeHtml(t.title)}')">Approve</button>` : ''}
                            </div>
                        </div>
                        <details class="expand-box">
                            <summary>Details &amp; Actions ▾</summary>
                            <div class="expand-body">
                                <div class="meta-pills">
                                    <span class="badge badge-muted">Level: ${t.taskLevel}</span>
                                    <span class="badge badge-muted">Size: ${t.capacitySize}</span>
                                    <span class="badge badge-muted">${t.estimatedHours}h</span>
                                    ${t.beginnerFriendly ? `<span class="badge badge-purple">Beginner Friendly</span>` : ''}
                                    <span>Depends on: <strong>${dep ? `#${dep.orderIndex} ${escapeHtml(dep.title)}` : 'None'}</strong></span>
                                </div>
                                ${t.description ? `<div>${escapeHtml(t.description)}</div>` : ''}
                                ${t.deliverableNotes ? `<div style="color:var(--success);">Deliverable Note: ${escapeHtml(t.deliverableNotes)}</div>` : ''}
                                ${isClientOrOrg() ? `
                                    <div class="actions-row" style="margin-top:0.2rem;">
                                        ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openEditTaskModal(${t.id})">Edit Task</button>` : ''}
                                        ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openReassignModal(${t.id}, '${escapeHtml(t.title)}', '${escapeHtml(t.requiredSkill)}')">Reassign</button>` : ''}
                                        <button class="btn btn-danger btn-sm" onclick="deleteTask(${t.id})">Delete Task</button>
                                    </div>` : ''}
                            </div>
                        </details>
                    </div>`;
                }).join('')}
            </div>
        </div>
    `;
}

function renderRecoveryPlanCard(plan) {
    let items = [];
    try { items = JSON.parse(plan.reassignmentsJson || '[]'); } catch (e) {}
    return `
        <div class="recovery-card">
            <div class="panel-header" style="margin-bottom:0.4rem;">
                <div>
                    <span class="badge badge-warning">Recovery Plan Proposed</span>
                    <strong style="margin-left:0.4rem;">${plan.strategy.replaceAll('_', ' ')}</strong>
                </div>
                ${isClientOrOrg() ? `
                    <div class="actions-row">
                        <button class="btn btn-outline btn-sm" onclick="cancelRecoveryPlan(${plan.id})">Undo / Cancel</button>
                        <button class="btn btn-success btn-sm" onclick="approveRecoveryPlan(${plan.id})">Approve Plan</button>
                    </div>` : `<span class="muted">Awaiting Client/Org Approval</span>`}
            </div>
            <p style="font-size:0.86rem;">
                Revised Cost: <strong>$${plan.revisedTotalCost}</strong> (Saves $${plan.costSavingsVsManual} vs manual) ·
                Finish: <strong>${plan.revisedCompletionDate}</strong> (${plan.daysSavedVsManual}d faster)
            </p>
            <details class="expand-box">
                <summary>View Reassignment Breakdown (${items.length} task${items.length === 1 ? '' : 's'}) ▾</summary>
                <div class="expand-body">
                    <table class="task-table">
                        <thead>
                            <tr><th>Task</th><th>From</th><th>Recommended</th><th>Type</th><th>New Cost</th></tr>
                        </thead>
                        <tbody>
                            ${items.map(it => `
                                <tr>
                                    <td><strong>${escapeHtml(it.taskTitle)}</strong></td>
                                    <td>${escapeHtml(it.fromFreelancerName)}</td>
                                    <td><strong>${escapeHtml(it.toFreelancerName)}</strong></td>
                                    <td><span class="badge ${it.assignmentType === 'INTERNAL_TEAM' ? 'badge-success' : 'badge-primary'}">${it.assignmentType.replace('_', ' ')}</span></td>
                                    <td>$${it.newTaskCost}</td>
                                </tr>
                            `).join('')}
                        </tbody>
                    </table>
                </div>
            </details>
        </div>
    `;
}

window.approveProjectTeam = async function(projectId) {
    await api(`/api/projects/${projectId}/approve-team`, { method: 'POST' });
    showToast('Team approved and project is now ACTIVE!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.simulateWithdrawal = async function(projectId) {
    const sel = document.getElementById('withdrawSelect');
    const flId = sel.value;
    const flName = sel.options[sel.selectedIndex]?.text || 'this member';
    if (!confirm(`Mark ${flName} as withdrawn from this project and generate a recovery plan? (You can still Undo / Cancel before approving.)`)) {
        return;
    }
    try {
        await api(`/api/projects/${projectId}/withdraw/${flId}`, { method: 'POST' });
        showToast('Withdrawal detected! Review the Recovery Plan or click Undo to cancel.');
        await Promise.all([loadProjects(), loadFreelancers()]);
    } catch (e) {
        showToast(e.message);
    }
};

window.cancelRecoveryPlan = async function(planId) {
    try {
        await api(`/api/projects/recovery-plans/${planId}/cancel`, { method: 'POST' });
        showToast('Withdrawal cancelled! Member and tasks restored to ACTIVE.');
        await Promise.all([loadProjects(), loadFreelancers()]);
    } catch (e) {
        showToast(e.message);
    }
};

window.approveRecoveryPlan = async function(planId) {
    await api(`/api/projects/recovery-plans/${planId}/approve`, { method: 'POST' });
    showToast('Recovery plan approved! Tasks reassigned and project resumed.');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.openTaskUpdateModal = function(taskId, title, progress) {
    document.getElementById('taskModalTitle').textContent = `Update Progress: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitTaskProgress(event, ${taskId})" class="form-grid">
            <div class="form-group full">
                <label>Progress (%): <span id="progVal">${progress}</span>%</label>
                <input type="range" id="taskProgInput" min="0" max="100" value="${progress}" oninput="document.getElementById('progVal').textContent=this.value">
            </div>
            <div class="form-group full">
                <label>Deliverable Notes</label>
                <textarea id="taskNotesInput" rows="3" placeholder="Summarize completed work or link to deliverable..."></textarea>
            </div>
            <div class="form-group full actions-row">
                <button type="submit" class="btn btn-primary">Save Progress</button>
                <button type="button" class="btn btn-success" onclick="submitTaskProgress(event, ${taskId}, true)">Submit for Client Approval</button>
            </div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitTaskProgress = async function(e, taskId, submitForApproval = false) {
    e.preventDefault();
    const progressPercent = Number(document.getElementById('taskProgInput').value);
    const deliverableNotes = document.getElementById('taskNotesInput').value;
    await api(`/api/projects/tasks/${taskId}/progress`, {
        method: 'PUT',
        body: JSON.stringify({ progressPercent, deliverableNotes, submitForApproval })
    });
    document.getElementById('taskModal').classList.add('hidden');
    showToast(submitForApproval ? 'Work submitted for client approval!' : 'Progress updated!');
    await loadProjectDetail(state.selectedProjectId);
};

window.openTaskApproveModal = function(taskId, title) {
    document.getElementById('taskModalTitle').textContent = `Approve Deliverable: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitTaskApproval(event, ${taskId})" class="form-grid">
            <div class="form-group full">
                <label>Rating (1-5)</label>
                <input type="number" id="approveRating" min="1" max="5" value="5" required>
            </div>
            <div class="form-group full">
                <label>Client Feedback</label>
                <textarea id="approveFeedback" rows="3" placeholder="Great collaboration and clean delivery!"></textarea>
            </div>
            <div class="form-group full">
                <button type="submit" class="btn btn-success full-width">Approve &amp; Complete Task</button>
            </div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitTaskApproval = async function(e, taskId) {
    e.preventDefault();
    const rating = Number(document.getElementById('approveRating').value);
    const feedback = document.getElementById('approveFeedback').value;
    await api(`/api/projects/tasks/${taskId}/approve`, {
        method: 'POST',
        body: JSON.stringify({ rating, feedback })
    });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task approved and freelancer rating updated!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.openReassignModal = function(taskId, title, requiredSkill) {
    const candidates = state.freelancers.filter(f => f.availabilityStatus !== 'UNAVAILABLE');
    document.getElementById('taskModalTitle').textContent = `Reassign Task: ${title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitTaskReassign(event, ${taskId})" class="form-grid">
            <div class="form-group full">
                <label>Required Skill: <span class="badge badge-primary">${escapeHtml(requiredSkill)}</span></label>
                <select id="reassignFreelancerId" required>
                    ${candidates.map(f => `<option value="${f.id}">${escapeHtml(f.user.name)} (${f.experienceLevel} · $${f.hourlyRate}/hr · $${f.monthlyRate}/mo · Skills: ${f.skills.join(', ')})</option>`).join('')}
                </select>
            </div>
            <div class="form-group full">
                <button type="submit" class="btn btn-primary full-width">Confirm Reassignment &amp; Recalculate Cost/SPOF</button>
            </div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitTaskReassign = async function(e, taskId) {
    e.preventDefault();
    const flId = document.getElementById('reassignFreelancerId').value;
    await api(`/api/projects/tasks/${taskId}/reassign/${flId}`, { method: 'PUT' });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task reassigned and SPOF / cost recalculated!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.openEditProjectModal = async function(projectId) {
    const detail = await api(`/api/projects/${projectId}`);
    const p = detail.project;
    document.getElementById('taskModalTitle').textContent = `Edit Project: ${p.title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitEditProject(event, ${p.id})" class="form-grid">
            <div class="form-group full"><label>Title</label><input type="text" id="epTitle" value="${escapeHtml(p.title)}" required></div>
            <div class="form-group full"><label>Description</label><textarea id="epDesc" rows="3" required>${escapeHtml(p.description || '')}</textarea></div>
            <div class="form-group"><label>Budget ($)</label><input type="number" id="epBudget" value="${p.budget}" min="100" required></div>
            <div class="form-group"><label>Deadline</label><input type="date" id="epDeadline" value="${p.deadline}" required></div>
            <div class="form-group full">
                <label>Payment Model</label>
                <select id="epPayment">
                    <option value="PER_TASK_FIXED" ${p.paymentModel === 'PER_TASK_FIXED' ? 'selected' : ''}>Per-Task Fixed</option>
                    <option value="PER_MONTH" ${p.paymentModel === 'PER_MONTH' ? 'selected' : ''}>Per-Month</option>
                    <option value="PER_PROJECT_DEADLINE" ${p.paymentModel === 'PER_PROJECT_DEADLINE' ? 'selected' : ''}>Per-Project Deadline</option>
                    <option value="HOURLY" ${p.paymentModel === 'HOURLY' ? 'selected' : ''}>Hourly</option>
                </select>
            </div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Save Project Changes</button></div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitEditProject = async function(e, projectId) {
    e.preventDefault();
    await api(`/api/projects/${projectId}`, {
        method: 'PUT',
        body: JSON.stringify({
            title: document.getElementById('epTitle').value,
            description: document.getElementById('epDesc').value,
            budget: Number(document.getElementById('epBudget').value),
            deadline: document.getElementById('epDeadline').value,
            paymentModel: document.getElementById('epPayment').value
        })
    });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Project updated and costs recalculated!');
    await loadProjects();
};

window.deleteProject = async function(projectId) {
    if (!confirm('Delete this project and all its tasks?')) return;
    await api(`/api/projects/${projectId}`, { method: 'DELETE' });
    state.selectedProjectId = null;
    showToast('Project deleted!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.openAddTaskModal = async function(projectId) {
    const detail = await api(`/api/projects/${projectId}`);
    const tasks = detail.tasks;
    document.getElementById('taskModalTitle').textContent = 'Add Task to Project';
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitAddTask(event, ${projectId})" class="form-grid">
            <div class="form-group full"><label>Task Title</label><input type="text" id="ntTitle" required placeholder="e.g., Notification Service"></div>
            <div class="form-group full"><label>Description</label><textarea id="ntDesc" rows="2"></textarea></div>
            <div class="form-group"><label>Required Skill</label><input type="text" id="ntSkill" required value="Spring Boot"></div>
            <div class="form-group"><label>Estimated Hours</label><input type="number" id="ntHours" min="2" value="16" required></div>
            <div class="form-group">
                <label>Task Level</label>
                <select id="ntLevel"><option value="LOW">LOW</option><option value="MEDIUM" selected>MEDIUM</option><option value="HIGH">HIGH</option><option value="CRITICAL">CRITICAL</option></select>
            </div>
            <div class="form-group">
                <label>Capacity Size</label>
                <select id="ntSize"><option value="SMALL">SMALL</option><option value="MEDIUM" selected>MEDIUM</option><option value="LARGE">LARGE</option></select>
            </div>
            <div class="form-group full">
                <label>Depends On Task</label>
                <select id="ntDep"><option value="">None</option>${tasks.map(t => `<option value="${t.id}">#${t.orderIndex} ${escapeHtml(t.title)}</option>`).join('')}</select>
            </div>
            <div class="form-group full"><label><input type="checkbox" id="ntBeginner"> Beginner-Friendly Task</label></div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Add Task &amp; Auto-Assign</button></div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitAddTask = async function(e, projectId) {
    e.preventDefault();
    await api(`/api/projects/${projectId}/tasks`, {
        method: 'POST',
        body: JSON.stringify({
            title: document.getElementById('ntTitle').value,
            description: document.getElementById('ntDesc').value,
            requiredSkill: document.getElementById('ntSkill').value,
            estimatedHours: Number(document.getElementById('ntHours').value),
            taskLevel: document.getElementById('ntLevel').value,
            capacitySize: document.getElementById('ntSize').value,
            dependsOnTaskId: document.getElementById('ntDep').value || null,
            beginnerFriendly: document.getElementById('ntBeginner').checked
        })
    });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task added and assigned!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.openEditTaskModal = async function(taskId) {
    const detail = await api(`/api/projects/${state.selectedProjectId}`);
    const t = detail.tasks.find(item => item.id === taskId);
    const others = detail.tasks.filter(item => item.id !== taskId);
    document.getElementById('taskModalTitle').textContent = `Edit Task: ${t.title}`;
    document.getElementById('taskModalBody').innerHTML = `
        <form onsubmit="submitEditTask(event, ${taskId})" class="form-grid">
            <div class="form-group full"><label>Task Title</label><input type="text" id="etTitle" value="${escapeHtml(t.title)}" required></div>
            <div class="form-group full"><label>Description</label><textarea id="etDesc" rows="2">${escapeHtml(t.description || '')}</textarea></div>
            <div class="form-group"><label>Required Skill</label><input type="text" id="etSkill" value="${escapeHtml(t.requiredSkill)}" required></div>
            <div class="form-group"><label>Estimated Hours</label><input type="number" id="etHours" min="2" value="${t.estimatedHours}" required></div>
            <div class="form-group">
                <label>Task Level</label>
                <select id="etLevel">
                    ${['LOW','MEDIUM','HIGH','CRITICAL'].map(l => `<option value="${l}" ${t.taskLevel === l ? 'selected' : ''}>${l}</option>`).join('')}
                </select>
            </div>
            <div class="form-group">
                <label>Capacity Size</label>
                <select id="etSize">
                    ${['SMALL','MEDIUM','LARGE'].map(s => `<option value="${s}" ${t.capacitySize === s ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
            </div>
            <div class="form-group full">
                <label>Depends On Task</label>
                <select id="etDep"><option value="">None</option>${others.map(o => `<option value="${o.id}" ${t.dependsOnTaskId === o.id ? 'selected' : ''}>#${o.orderIndex} ${escapeHtml(o.title)}</option>`).join('')}</select>
            </div>
            <div class="form-group full"><button type="submit" class="btn btn-primary full-width">Save Task Changes</button></div>
        </form>
    `;
    document.getElementById('taskModal').classList.remove('hidden');
};

window.submitEditTask = async function(e, taskId) {
    e.preventDefault();
    await api(`/api/projects/tasks/${taskId}`, {
        method: 'PUT',
        body: JSON.stringify({
            title: document.getElementById('etTitle').value,
            description: document.getElementById('etDesc').value,
            requiredSkill: document.getElementById('etSkill').value,
            estimatedHours: Number(document.getElementById('etHours').value),
            taskLevel: document.getElementById('etLevel').value,
            capacitySize: document.getElementById('etSize').value,
            dependsOnTaskId: document.getElementById('etDep').value || null
        })
    });
    document.getElementById('taskModal').classList.add('hidden');
    showToast('Task updated!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.deleteTask = async function(taskId) {
    if (!confirm('Delete this task?')) return;
    await api(`/api/projects/tasks/${taskId}`, { method: 'DELETE' });
    showToast('Task deleted!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

async function handleCreateProject(e) {
    e.preventDefault();
    const client = isClientOrOrg() ? state.currentUser : (state.users.find(u => u.role === 'CLIENT' || u.role === 'ORGANIZATION') || state.currentUser);
    const tid = document.getElementById('projTemplate').value;
    const skillsRaw = document.getElementById('projSkills').value;
    const payload = {
        clientId: client.id,
        title: document.getElementById('projTitle').value,
        description: document.getElementById('projDesc').value,
        templateId: tid ? Number(tid) : null,
        budget: Number(document.getElementById('projBudget').value),
        deadline: document.getElementById('projDeadline').value,
        paymentModel: document.getElementById('projPaymentModel').value,
        requiredSkills: skillsRaw ? skillsRaw.split(',').map(s => s.trim()).filter(Boolean) : []
    };
    const detail = await api('/api/projects', { method: 'POST', body: JSON.stringify(payload) });
    state.selectedProjectId = detail.project.id;
    showToast('Project created with Smart Team Recommendation!');
    switchView('projects');
    await loadProjects();
}

async function loadTalent() {
    await loadFreelancers();
    renderTalentGrid();
}

function renderTalentGrid() {
    const q = document.getElementById('talentSearch').value.toLowerCase();
    const lvl = document.getElementById('talentLevelFilter').value;
    const filtered = state.freelancers.filter(f => {
        const matchLvl = !lvl || f.experienceLevel === lvl;
        const matchQ = !q || f.user.name.toLowerCase().includes(q)
            || f.headline.toLowerCase().includes(q)
            || f.skills.some(s => s.toLowerCase().includes(q));
        return matchLvl && matchQ;
    });
    document.getElementById('talentGrid').innerHTML = filtered.map(f => `
        <div class="talent-card">
            <div class="panel-header" style="margin-bottom:0.3rem;">
                <strong>${escapeHtml(f.user.name)}</strong>
                <span class="badge ${f.availabilityStatus === 'AVAILABLE' ? 'badge-success' : (f.availabilityStatus === 'BUSY' ? 'badge-warning' : 'badge-danger')}">${f.availabilityStatus === 'AVAILABLE' ? 'FREE' : f.availabilityStatus}</span>
            </div>
            <div class="muted" style="font-size:0.82rem;">${escapeHtml(f.headline)}</div>
            <div class="project-meta" style="margin-top:0.55rem;">
                <span class="badge badge-purple">${f.experienceLevel}</span>
                <strong>$${f.hourlyRate}/hr</strong>
            </div>
            <details class="expand-box">
                <summary>Skills &amp; Rates ▾</summary>
                <div class="expand-body">
                    <div class="skill-chips">${f.skills.map(s => `<span class="chip">${escapeHtml(s)}</span>`).join('')}</div>
                    <div>Monthly: <strong>$${f.monthlyRate}/mo</strong> · Project: <strong>$${f.projectRate}/proj</strong></div>
                    <div>★ ${f.rating} (${f.completedTasksCount} done) · ${f.weeklyCapacityHours - f.allocatedHours}h/${f.weeklyCapacityHours}h free</div>
                </div>
            </details>
        </div>
    `).join('');
}

async function loadAnalytics() {
    const data = await api('/api/projects/analytics/evaluation');
    document.getElementById('analyticsKpis').innerHTML = `
        <div class="kpi-card"><div class="muted">Total Projects</div><div class="kpi-num">${data.totalProjects}</div><div class="muted">${data.totalTasks} decomposed tasks</div></div>
        <div class="kpi-card"><div class="muted">Cost Saved vs Manual</div><div class="kpi-num" style="color:var(--success);">$${data.totalCostSavedVsManual}</div><div class="muted">Across ${data.recoveryPlansGenerated} recovery plan(s)</div></div>
        <div class="kpi-card"><div class="muted">Days Saved vs Manual</div><div class="kpi-num" style="color:var(--primary);">${data.totalDaysSavedVsManual}d</div><div class="muted">${data.recoveredTasksCount} task(s) recovered</div></div>
        <div class="kpi-card"><div class="muted">SPOF Risks Flagged</div><div class="kpi-num" style="color:var(--warning);">${data.spofTasksIdentified}</div><div class="muted">Single-member skill dependencies</div></div>
        <div class="kpi-card"><div class="muted">Beginner Opportunities</div><div class="kpi-num" style="color:var(--purple);">${data.beginnerOpportunitiesAssigned}</div><div class="muted">Individual tasks matched to beginners</div></div>
    `;

    const hist = document.getElementById('recoveryHistoryList');
    if (!data.recoveryPlans || data.recoveryPlans.length === 0) {
        hist.innerHTML = `<div class="muted" style="padding:1rem 0;">No recovery events triggered yet. Go to Projects &amp; Workspace and click "Simulate Withdrawal &amp; Recover" on an active project to evaluate Crewova's recovery engine!</div>`;
        return;
    }
    hist.innerHTML = data.recoveryPlans.map(rp => `
        <div class="stat-box" style="margin-top:0.65rem;">
            <div class="panel-header" style="margin-bottom:0.25rem;">
                <strong>${rp.strategy.replaceAll('_', ' ')}</strong>
                <span class="badge ${rp.status === 'APPROVED' ? 'badge-success' : 'badge-warning'}">${rp.status}</span>
            </div>
            <p style="font-size:0.86rem;">${escapeHtml(rp.summary)}</p>
        </div>
    `).join('');
}

async function handleRegister(e) {
    e.preventDefault();
    const role = document.getElementById('regRole').value;
    const payload = {
        name: document.getElementById('regName').value,
        email: document.getElementById('regEmail').value,
        password: document.getElementById('regPass').value,
        role
    };
    if (role === 'FREELANCER') {
        payload.experienceLevel = document.getElementById('regExpLevel').value;
        payload.hourlyRate = Number(document.getElementById('regRate').value);
        payload.monthlyRate = Number(document.getElementById('regMonthlyRate').value);
        payload.projectRate = Number(document.getElementById('regProjectRate').value);
        payload.preferredBillingModel = document.getElementById('regBillingModel').value;
        payload.weeklyCapacityHours = Number(document.getElementById('regCapacity').value);
        payload.headline = document.getElementById('regHeadline').value;
        payload.skills = document.getElementById('regSkills').value.split(',').map(s => s.trim()).filter(Boolean);
    }
    const user = await api('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) });
    await Promise.all([loadUsers(), loadFreelancers()]);
    state.currentUser = user;
    document.getElementById('quickUserSelect').value = user.id;
    updateRoleUI();
    document.getElementById('authModal').classList.add('hidden');
    showToast(`Welcome, ${user.name}!`);
}

async function handleLogin(e) {
    e.preventDefault();
    try {
        const user = await api('/api/auth/login', {
            method: 'POST',
            body: JSON.stringify({
                email: document.getElementById('loginEmail').value,
                password: document.getElementById('loginPass').value,
                portal: state.activePortal
            })
        });
        state.currentUser = user;
        document.getElementById('quickUserSelect').value = user.id;
        updateRoleUI();
        document.getElementById('authModal').classList.add('hidden');
        showToast(`Signed in to ${state.activePortal} Portal as ${user.name}`);
        if (state.selectedProjectId) loadProjectDetail(state.selectedProjectId);
    } catch (err) {
        showToast(err.message);
    }
}

window.toggleMyTasksFilter = function() {
    state.myTasksOnly = !state.myTasksOnly;
    if (state.selectedProjectId) loadProjectDetail(state.selectedProjectId);
};

async function loadProfileView() {
    const box = document.getElementById('profileContainer');
    const u = state.currentUser;
    if (!u) {
        box.innerHTML = `<div class="empty-state">Please sign in to view your profile.</div>`;
        return;
    }
    if (u.role !== 'FREELANCER') {
        box.innerHTML = `
            <div class="panel-header">
                <div>
                    <h2>${escapeHtml(u.name)}</h2>
                    <p class="muted">${escapeHtml(u.email)}</p>
                </div>
                <span class="badge ${u.role === 'ORGANIZATION' ? 'badge-purple' : 'badge-primary'}">${u.role} ACCESS LEVEL</span>
            </div>
            <div class="stat-box">
                <div class="label">Granted Permissions</div>
                <ul style="margin:0.5rem 0 0 1.25rem; font-size:0.9rem;">
                    <li>Post projects with flexible billing models (Hourly, Per-Task, Per-Month, Per-Project Deadline)</li>
                    <li>Approve recommended teams and manually reassign tasks</li>
                    <li>Review &amp; approve submitted deliverables with ratings &amp; feedback</li>
                    <li>Trigger &amp; approve Project Recovery plans</li>
                    <li>View organization-wide Recovery Evaluation analytics</li>
                </ul>
            </div>
        `;
        return;
    }

    const [fp, myTasks] = await Promise.all([
        api(`/api/freelancers/by-user/${u.id}`),
        u.freelancerProfileId ? api(`/api/projects/my-tasks/${u.freelancerProfileId}`) : Promise.resolve([])
    ]);
    box.innerHTML = `
        <div class="panel-header">
            <div>
                <h2>${escapeHtml(fp.user.name)} — Member Profile</h2>
                <p class="muted">${escapeHtml(fp.user.email)} · ${fp.experienceLevel} · ★ ${fp.rating} (${fp.completedTasksCount} tasks completed)</p>
            </div>
            <span class="badge ${fp.availabilityStatus === 'AVAILABLE' ? 'badge-success' : (fp.availabilityStatus === 'BUSY' ? 'badge-warning' : 'badge-danger')}">
                ${fp.availabilityStatus === 'AVAILABLE' ? 'FREE (AVAILABLE)' : fp.availabilityStatus}
            </span>
        </div>

        <div class="stat-box" style="margin-bottom:1rem;">
            <div class="label">Quick Availability Status (Free / Busy)</div>
            <div class="actions-row" style="margin-top:0.5rem;">
                <button class="btn ${fp.availabilityStatus === 'AVAILABLE' ? 'btn-success' : 'btn-outline'}" onclick="setMyAvailability(${fp.id}, 'AVAILABLE')">FREE (Available)</button>
                <button class="btn ${fp.availabilityStatus === 'BUSY' ? 'btn-warning' : 'btn-outline'}" onclick="setMyAvailability(${fp.id}, 'BUSY')">BUSY</button>
                <button class="btn ${fp.availabilityStatus === 'UNAVAILABLE' ? 'btn-danger' : 'btn-outline'}" onclick="setMyAvailability(${fp.id}, 'UNAVAILABLE')">UNAVAILABLE</button>
            </div>
        </div>

        <form onsubmit="saveMyProfile(event, ${fp.id})" class="form-grid">
            <div class="form-group full">
                <label>Headline</label>
                <input type="text" id="profHeadline" value="${escapeHtml(fp.headline)}" required>
            </div>
            <div class="form-group">
                <label>Hourly Rate ($)</label>
                <input type="number" id="profHourly" value="${fp.hourlyRate}" min="5" step="1" required>
            </div>
            <div class="form-group">
                <label>Monthly Rate ($)</label>
                <input type="number" id="profMonthly" value="${fp.monthlyRate}" min="100" step="50" required>
            </div>
            <div class="form-group">
                <label>Per-Project Rate ($)</label>
                <input type="number" id="profProject" value="${fp.projectRate}" min="100" step="50" required>
            </div>
            <div class="form-group">
                <label>Preferred Billing Model</label>
                <select id="profBilling">
                    <option value="HOURLY" ${fp.preferredBillingModel === 'HOURLY' ? 'selected' : ''}>Hourly</option>
                    <option value="PER_TASK_FIXED" ${fp.preferredBillingModel === 'PER_TASK_FIXED' ? 'selected' : ''}>Per-Task Fixed</option>
                    <option value="PER_MONTH" ${fp.preferredBillingModel === 'PER_MONTH' ? 'selected' : ''}>Per-Month</option>
                    <option value="PER_PROJECT_DEADLINE" ${fp.preferredBillingModel === 'PER_PROJECT_DEADLINE' ? 'selected' : ''}>Per-Project Deadline</option>
                </select>
            </div>
            <div class="form-group">
                <label>Weekly Capacity (hrs)</label>
                <input type="number" id="profCap" value="${fp.weeklyCapacityHours}" min="5" max="60" required>
            </div>
            <div class="form-group">
                <label>Skills (comma-separated)</label>
                <input type="text" id="profSkills" value="${escapeHtml((fp.skills || []).join(', '))}" required>
            </div>
            <div class="form-group full">
                <button type="submit" class="btn btn-primary">Save Profile Changes</button>
            </div>
        </form>

        <div style="margin-top:1.5rem;">
            <h3>My Assigned Projects &amp; Tasks (${myTasks.length})</h3>
            ${myTasks.length === 0 ? `<p class="muted" style="margin-top:0.4rem;">No tasks assigned yet.</p>` : `
                <div class="task-list">
                    ${myTasks.map(item => `
                        <div class="task-card">
                            <div class="task-card-main">
                                <div>
                                    <strong>${escapeHtml(item.task.title)}</strong>
                                    <div class="muted" style="font-size:0.78rem;">Project: ${escapeHtml(item.projectTitle)} · Due: ${item.projectDeadline}</div>
                                </div>
                                <span class="badge ${statusBadgeClass(item.task.status)}">${item.task.status} (${item.task.progressPercent}%)</span>
                                <button class="btn btn-outline btn-sm" onclick="openProjectFromProfile(${item.projectId})">Open Project</button>
                            </div>
                        </div>
                    `).join('')}
                </div>
            `}
        </div>
    `;
}

window.openProjectFromProfile = async function(projectId) {
    state.selectedProjectId = projectId;
    switchView('projects');
    await loadProjects();
};

window.setMyAvailability = async function(fpId, status) {
    await api(`/api/freelancers/${fpId}/availability`, {
        method: 'PUT',
        body: JSON.stringify({ availabilityStatus: status })
    });
    showToast(`Availability updated to ${status === 'AVAILABLE' ? 'FREE (AVAILABLE)' : status}!`);
    await Promise.all([loadFreelancers(), loadProfileView()]);
};

window.saveMyProfile = async function(e, fpId) {
    e.preventDefault();
    const payload = {
        headline: document.getElementById('profHeadline').value,
        hourlyRate: Number(document.getElementById('profHourly').value),
        monthlyRate: Number(document.getElementById('profMonthly').value),
        projectRate: Number(document.getElementById('profProject').value),
        preferredBillingModel: document.getElementById('profBilling').value,
        weeklyCapacityHours: Number(document.getElementById('profCap').value),
        skills: document.getElementById('profSkills').value.split(',').map(s => s.trim()).filter(Boolean)
    };
    await api(`/api/freelancers/${fpId}`, {
        method: 'PUT',
        body: JSON.stringify(payload)
    });
    showToast('Profile updated!');
    await Promise.all([loadFreelancers(), loadProfileView()]);
};

function statusBadgeClass(status) {
    switch (status) {
        case 'ACTIVE': case 'APPROVED': case 'RECOVERED': return 'badge-success';
        case 'RECOMMENDED': case 'IN_PROGRESS': case 'SUBMITTED': return 'badge-primary';
        case 'RECOVERY_NEEDED': case 'AT_RISK': return 'badge-danger';
        case 'TODO': return 'badge-warning';
        default: return 'badge-muted';
    }
}

function escapeHtml(str) {
    if (!str) return '';
    return String(str).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

init();
