const state = {
    users: [],
    currentUser: null,
    projects: [],
    selectedProjectId: null,
    templates: [],
    freelancers: []
};

async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
        throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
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
        showToast(`Active user: ${state.currentUser?.name || 'Guest'}`);
        if (state.selectedProjectId) loadProjectDetail(state.selectedProjectId);
    });

    document.getElementById('projTemplate').addEventListener('change', renderTemplatePreview);
    document.getElementById('createProjectForm').addEventListener('submit', handleCreateProject);
    document.getElementById('talentSearch').addEventListener('input', renderTalentGrid);
    document.getElementById('talentLevelFilter').addEventListener('change', renderTalentGrid);
    document.getElementById('refreshAnalyticsBtn').addEventListener('click', loadAnalytics);

    // Auth Modal
    const authModal = document.getElementById('authModal');
    document.getElementById('openAuthModalBtn').addEventListener('click', () => authModal.classList.remove('hidden'));
    document.getElementById('closeAuthModalBtn').addEventListener('click', () => authModal.classList.add('hidden'));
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
}

async function loadTemplates() {
    state.templates = await api('/api/templates');
    const sel = document.getElementById('projTemplate');
    sel.innerHTML = `<option value="">-- Custom Skills (No Template) --</option>` +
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
        box.innerHTML = '';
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
                ${project.status === 'RECOMMENDED'
                    ? `<button class="btn btn-success" onclick="approveProjectTeam(${project.id})">Approve Recommended Team</button>`
                    : ''}
            </div>
        </div>

        <div class="summary-strip">
            <div class="stat-box"><div class="label">Budget / Est. Cost</div><div class="value">$${project.budget} / $${project.estimatedCost || 0}</div></div>
            <div class="stat-box"><div class="label">Deadline / Est. Finish</div><div class="value">${project.deadline} <span class="muted" style="font-size:0.78rem;">(${project.estimatedCompletionDate || '-'})</span></div></div>
            <div class="stat-box"><div class="label">SPOF Risk Tasks</div><div class="value" style="color:${spofTaskCount > 0 ? 'var(--warning)' : 'var(--success)'};">${spofTaskCount} task(s)</div></div>
            <div class="stat-box"><div class="label">Beginner Opportunities</div><div class="value" style="color:var(--purple);">${beginnerTaskCount} task(s)</div></div>
        </div>

        ${proposedPlan ? renderRecoveryPlanCard(proposedPlan) : ''}

        <div style="margin-top:1.1rem;">
            <div class="panel-header" style="margin-bottom:0.4rem;">
                <h3>Tasks &amp; Dependency Map</h3>
                ${project.status === 'ACTIVE' && activeTeam.length > 0 ? `
                    <div class="actions-row">
                        <select id="withdrawSelect" style="font-size:0.8rem;">
                            ${activeTeam.map(m => `<option value="${m.id}">${escapeHtml(m.user.name)} (${m.experienceLevel})</option>`).join('')}
                        </select>
                        <button class="btn btn-danger btn-sm" onclick="simulateWithdrawal(${project.id})">Simulate Withdrawal &amp; Recover</button>
                    </div>
                ` : ''}
            </div>
            <table class="task-table">
                <thead>
                    <tr>
                        <th># &amp; Task</th>
                        <th>Skill &amp; Risk</th>
                        <th>Depends On</th>
                        <th>Assigned Freelancer</th>
                        <th>Progress</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                    ${tasks.map(t => {
                        const dep = t.dependsOnTaskId ? taskById[t.dependsOnTaskId] : null;
                        const fl = t.assignedFreelancer;
                        return `
                        <tr>
                            <td>
                                <strong>#${t.orderIndex} ${escapeHtml(t.title)}</strong>
                                <div class="muted" style="font-size:0.78rem;">${t.estimatedHours}h · Level: <strong>${t.taskLevel}</strong> · Size: <strong>${t.capacitySize}</strong> · Est. <strong>$${t.estimatedCost || 0}</strong></div>
                                ${t.deliverableNotes ? `<div style="font-size:0.76rem; color:var(--success); margin-top:2px;">Note: ${escapeHtml(t.deliverableNotes)}</div>` : ''}
                            </td>
                            <td>
                                <span class="badge badge-primary">${escapeHtml(t.requiredSkill)}</span>
                                ${t.singlePointOfFailure ? `<div style="margin-top:3px;"><span class="badge badge-warning" title="Only 1 member on team has this skill">SPOF Risk</span></div>` : ''}
                                ${t.beginnerFriendly ? `<div style="margin-top:3px;"><span class="badge badge-purple">Beginner Friendly</span></div>` : ''}
                            </td>
                            <td>${dep ? `#${dep.orderIndex} ${escapeHtml(dep.title)}` : '<span class="muted">None</span>'}</td>
                            <td>
                                ${fl ? `<strong>${escapeHtml(fl.user.name)}</strong><div class="muted" style="font-size:0.76rem;">$${fl.hourlyRate}/hr · $${fl.monthlyRate}/mo · $${fl.projectRate}/proj</div><div class="muted" style="font-size:0.74rem;">${fl.experienceLevel}</div>` : '<span class="badge badge-danger">Unassigned</span>'}
                            </td>
                            <td style="min-width:110px;">
                                <span class="badge ${statusBadgeClass(t.status)}">${t.status}</span>
                                <div class="progress-track"><div class="progress-fill" style="width:${t.progressPercent}%"></div></div>
                                <span class="muted" style="font-size:0.75rem;">${t.progressPercent}%</span>
                            </td>
                            <td>
                                <div class="actions-row">
                                    ${t.status !== 'APPROVED' ? `<button class="btn btn-outline btn-sm" onclick="openTaskUpdateModal(${t.id}, '${escapeHtml(t.title)}', ${t.progressPercent})">Update</button>` : ''}
                                    ${t.status === 'SUBMITTED' ? `<button class="btn btn-success btn-sm" onclick="openTaskApproveModal(${t.id}, '${escapeHtml(t.title)}')">Approve</button>` : ''}
                                </div>
                            </td>
                        </tr>`;
                    }).join('')}
                </tbody>
            </table>
        </div>
    `;
}

function renderRecoveryPlanCard(plan) {
    let items = [];
    try { items = JSON.parse(plan.reassignmentsJson || '[]'); } catch (e) {}
    return `
        <div class="recovery-card">
            <div class="panel-header" style="margin-bottom:0.5rem;">
                <div>
                    <span class="badge badge-warning">Recovery Plan Proposed</span>
                    <h3 style="margin-top:0.25rem;">${plan.strategy.replaceAll('_', ' ')}</h3>
                </div>
                <button class="btn btn-success" onclick="approveRecoveryPlan(${plan.id})">Approve Recovery Plan</button>
            </div>
            <p style="font-size:0.9rem;">${escapeHtml(plan.summary)}</p>
            <div class="comparison-grid">
                <div class="stat-box">
                    <div class="label">Crewova Revised Cost</div>
                    <div class="value" style="color:var(--success);">$${plan.revisedTotalCost}</div>
                    <div class="muted" style="font-size:0.75rem;">Manual Baseline: $${plan.manualBaselineCost} (Saves $${plan.costSavingsVsManual})</div>
                </div>
                <div class="stat-box">
                    <div class="label">Crewova Revised Finish</div>
                    <div class="value" style="color:var(--primary);">${plan.revisedCompletionDate}</div>
                    <div class="muted" style="font-size:0.75rem;">Manual Baseline: ${plan.manualBaselineCompletionDate} (Saves ${plan.daysSavedVsManual}d)</div>
                </div>
            </div>
            <table class="task-table">
                <thead>
                    <tr><th>Affected Task</th><th>From</th><th>Recommended Assignee</th><th>Strategy</th><th>New Cost</th></tr>
                </thead>
                <tbody>
                    ${items.map(it => `
                        <tr>
                            <td><strong>${escapeHtml(it.taskTitle)}</strong> <span class="muted">(${it.estimatedHours}h left)</span></td>
                            <td>${escapeHtml(it.fromFreelancerName)}</td>
                            <td><strong>${escapeHtml(it.toFreelancerName)}</strong> ($${it.toHourlyRate}/hr)</td>
                            <td><span class="badge ${it.assignmentType === 'INTERNAL_TEAM' ? 'badge-success' : 'badge-primary'}">${it.assignmentType.replace('_', ' ')}</span><div class="muted" style="font-size:0.75rem;">${escapeHtml(it.strategyNote)}</div></td>
                            <td>$${it.newTaskCost}</td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        </div>
    `;
}

window.approveProjectTeam = async function(projectId) {
    await api(`/api/projects/${projectId}/approve-team`, { method: 'POST' });
    showToast('Team approved and project is now ACTIVE!');
    await Promise.all([loadProjects(), loadFreelancers()]);
};

window.simulateWithdrawal = async function(projectId) {
    const flId = document.getElementById('withdrawSelect').value;
    try {
        await api(`/api/projects/${projectId}/withdraw/${flId}`, { method: 'POST' });
        showToast('Withdrawal detected! Crewova generated a recovery plan.');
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

async function handleCreateProject(e) {
    e.preventDefault();
    const client = state.users.find(u => u.role === 'CLIENT') || state.currentUser;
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
            <div class="panel-header" style="margin-bottom:0.4rem;">
                <strong>${escapeHtml(f.user.name)}</strong>
                <span class="badge ${f.availabilityStatus === 'AVAILABLE' ? 'badge-success' : (f.availabilityStatus === 'BUSY' ? 'badge-warning' : 'badge-danger')}">${f.availabilityStatus}</span>
            </div>
            <div class="muted" style="font-size:0.82rem;">${escapeHtml(f.headline)}</div>
            <div class="skill-chips">${f.skills.map(s => `<span class="chip">${escapeHtml(s)}</span>`).join('')}</div>
            <div class="project-meta" style="margin-top:0.5rem;">
                <span><span class="badge badge-purple">${f.experienceLevel}</span> · ★ ${f.rating} (${f.completedTasksCount} done)</span>
                <span class="badge badge-primary">${(f.preferredBillingModel || 'HOURLY').replaceAll('_', ' ')}</span>
            </div>
            <div class="muted" style="font-size:0.78rem; margin-top:0.35rem;">Rates: <strong>$${f.hourlyRate}/hr</strong> · <strong>$${f.monthlyRate}/mo</strong> · <strong>$${f.projectRate}/proj</strong></div>
            <div class="muted" style="font-size:0.78rem; margin-top:0.2rem;">Capacity: ${f.weeklyCapacityHours - f.allocatedHours}h / ${f.weeklyCapacityHours}h free</div>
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
                password: document.getElementById('loginPass').value
            })
        });
        state.currentUser = user;
        document.getElementById('quickUserSelect').value = user.id;
        document.getElementById('authModal').classList.add('hidden');
        showToast(`Signed in as ${user.name}`);
    } catch (err) {
        showToast(err.message);
    }
}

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
