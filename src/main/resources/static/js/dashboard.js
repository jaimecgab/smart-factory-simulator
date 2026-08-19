const elements = {
    status: document.querySelector('#factoryStatus'),
    light: document.querySelector('#statusLight'),
    uptime: document.querySelector('#uptime'),
    wip: document.querySelector('#wipCount'),
    total: document.querySelector('#totalParts'),
    good: document.querySelector('#goodParts'),
    rejected: document.querySelector('#rejectedParts'),
    rate: document.querySelector('#productionRate'),
    quality: document.querySelector('#quality'),
    oee: document.querySelector('#oee'),
    machines: document.querySelector('#machineLine'),
    events: document.querySelector('#eventLog'),
    eventCount: document.querySelector('#eventCount'),
    robotName: document.querySelector('#robotName'),
    robotState: document.querySelector('#robotState'),
    robotCycles: document.querySelector('#robotCycles'),
    robotRuntime: document.querySelector('#robotRuntime'),
    robotPart: document.querySelector('#robotPart'),
    robotFailures: document.querySelector('#robotFailures'),
    toast: document.querySelector('#toast')
};

const stationCodes = {
    RAW_MATERIAL: 'RAW',
    CNC: 'CNC',
    ROBOT: 'R01',
    INSPECTION: 'QC',
    PACKAGING: 'PKG'
};

async function api(path, options = {}) {
    const response = await fetch(path, {
        headers: { 'Content-Type': 'application/json' },
        ...options
    });
    if (!response.ok) {
        const body = await response.json().catch(() => ({}));
        throw new Error(body.error || `Request failed (${response.status})`);
    }
    return response.json();
}

function formatDuration(seconds) {
    const value = Math.max(0, Number(seconds) || 0);
    const hours = Math.floor(value / 3600).toString().padStart(2, '0');
    const minutes = Math.floor((value % 3600) / 60).toString().padStart(2, '0');
    const secs = Math.floor(value % 60).toString().padStart(2, '0');
    return `${hours}:${minutes}:${secs}`;
}

function updateStatus(status) {
    const stateClass = status.state.toLowerCase();
    elements.status.textContent = status.state;
    elements.light.className = `status-light ${stateClass}`;
    elements.uptime.textContent = `Uptime ${formatDuration(status.operatingTimeSeconds)}`;
    elements.wip.textContent = `WIP ${status.activeParts}`;
    document.querySelector('#startButton').disabled = status.running;
    document.querySelector('#stopButton').disabled = !status.running;
    document.querySelector('#failureButton').disabled = !status.running;
}

function updateStats(stats) {
    elements.total.textContent = stats.totalParts;
    elements.good.textContent = stats.goodParts;
    elements.rejected.textContent = stats.rejectedParts;
    elements.rate.textContent = stats.productionPerMinute.toFixed(1);
    elements.quality.textContent = `${stats.qualityPercent.toFixed(1)}% QUALITY`;
    elements.oee.textContent = `${stats.oeePercent.toFixed(1)}%`;
}

function updateMachines(machines) {
    elements.machines.replaceChildren(...machines.map(machine => {
        const article = document.createElement('article');
        const state = machine.state.toLowerCase();
        article.className = `machine ${state}`;
        article.innerHTML = `
            <div class="machine-node"><span>${stationCodes[machine.station]}</span></div>
            <div class="machine-copy">
                <h3></h3>
                <span class="state-tag ${state}">${machine.state}</span>
                <div class="machine-data">
                    <span>CYCLES <b>${machine.cyclesCompleted}</b></span>
                    <span>FAULTS <b>${machine.failureCount}</b></span>
                    <span>LOAD <b></b></span>
                </div>
            </div>`;
        article.querySelector('h3').textContent = machine.name;
        article.querySelector('.machine-data span:last-child b').textContent = machine.currentPart || 'IDLE';
        return article;
    }));
}

function updateRobot(robot) {
    const state = robot.state.toLowerCase();
    elements.robotName.textContent = robot.name;
    elements.robotState.textContent = robot.state;
    elements.robotState.className = `state-tag ${state}`;
    elements.robotCycles.textContent = robot.cyclesCompleted;
    elements.robotRuntime.textContent = formatDuration(robot.operatingTimeSeconds);
    elements.robotPart.textContent = robot.currentPart || 'IDLE';
    elements.robotFailures.textContent = robot.failureCount;
}

function updateEvents(events) {
    elements.eventCount.textContent = `${events.length} EVENT${events.length === 1 ? '' : 'S'}`;
    if (!events.length) {
        elements.events.innerHTML = '<div class="empty-state">No events recorded. Start the factory to begin.</div>';
        return;
    }
    elements.events.replaceChildren(...events.map(event => {
        const row = document.createElement('div');
        const level = event.severity.toLowerCase();
        row.className = 'event-row';
        const time = new Date(event.timestamp).toLocaleTimeString([], { hour12: false });
        row.innerHTML = `
            <span class="event-time">${time}</span>
            <span class="event-level ${level}">${event.severity}</span>
            <span class="event-source"></span>
            <span class="event-message"></span>`;
        row.querySelector('.event-source').textContent = event.station || 'FACTORY';
        row.querySelector('.event-message').textContent = event.message;
        return row;
    }));
}

async function refresh() {
    try {
        const [status, stats, machines, robot, events] = await Promise.all([
            api('/api/factory/status'),
            api('/api/production/stats'),
            api('/api/machines'),
            api('/api/robot'),
            api('/api/events?limit=60')
        ]);
        updateStatus(status);
        updateStats(stats);
        updateMachines(machines);
        updateRobot(robot);
        updateEvents(events);
    } catch (error) {
        showToast(error.message);
    }
}

async function performAction(action, button) {
    button.disabled = true;
    try {
        await api(`/api/factory/${action}`, { method: 'POST' });
        await refresh();
    } catch (error) {
        showToast(error.message);
    } finally {
        button.disabled = false;
    }
}

function showToast(message) {
    elements.toast.textContent = message;
    elements.toast.classList.add('show');
    window.clearTimeout(showToast.timeout);
    showToast.timeout = window.setTimeout(() => elements.toast.classList.remove('show'), 3500);
}

function updateClock() {
    const now = new Date();
    document.querySelector('#date').textContent = now.toLocaleDateString([], {
        year: 'numeric', month: 'short', day: '2-digit'
    }).toUpperCase();
    document.querySelector('#clock').textContent = now.toLocaleTimeString([], { hour12: false });
}

document.querySelectorAll('[data-action]').forEach(button => {
    button.addEventListener('click', () => performAction(button.dataset.action, button));
});

updateClock();
refresh();
window.setInterval(updateClock, 1000);
window.setInterval(refresh, 1000);
