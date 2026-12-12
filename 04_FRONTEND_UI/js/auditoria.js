(() => {
    const PAGE_SIZE = 50;
    const elements = {};
    let page = 0;
    let totalPages = 0;
    let currentContent = [];
    let requestController = null;
    let actorDebounce = null;

    function setCell(row, value) {
        const cell = document.createElement('td');
        cell.textContent = displayValue(value);
        row.appendChild(cell);
    }

    function displayValue(value) {
        if (value === null || value === undefined || value === '') return '—';
        if (typeof value === 'object') return JSON.stringify(value);
        return String(value);
    }

    function formatTimestamp(value) {
        if (!value) return '—';
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return String(value);
        return new Intl.DateTimeFormat('es-PE', {
            dateStyle: 'medium',
            timeStyle: 'medium',
            timeZone: 'UTC'
        }).format(date);
    }

    function renderRows(events) {
        const fragment = document.createDocumentFragment();
        events.forEach(event => {
            const row = document.createElement('tr');
            setCell(row, formatTimestamp(event.occurredAt));
            const option = Array.from(elements.eventType.options).find(item => item.value === event.eventType);
            setCell(row, option?.textContent || event.eventType);
            setCell(row, event.outcome);
            const actor = [event.actorIdentifier, event.actorRole].filter(Boolean).join(' · ');
            setCell(row, actor);
            const resource = [event.resourceType, event.resourceId].filter(Boolean).join(' · ');
            setCell(row, resource);
            setCell(row, event.sourceIp);
            fragment.appendChild(row);
        });
        elements.body.replaceChildren(fragment);
    }

    function renderMessage(message, state) {
        const row = document.createElement('tr');
        const cell = document.createElement('td');
        cell.colSpan = 6;
        cell.className = `audit-state audit-state-${state}`;
        cell.textContent = message;
        row.appendChild(cell);
        elements.body.replaceChildren(row);
        elements.state.textContent = message;
    }

    function updatePagination(response) {
        const serverPage = Number(response.page);
        if (Number.isInteger(serverPage) && serverPage >= 0) page = serverPage;
        const serverTotalPages = Number(response.totalPages);
        totalPages = Number.isInteger(serverTotalPages) && serverTotalPages >= 0 ? serverTotalPages : 0;
        const totalElements = Number(response.totalElements);
        const totalLabel = Number.isFinite(totalElements) ? totalElements : currentContent.length;
        elements.counter.textContent = `${totalLabel} evento${totalLabel === 1 ? '' : 's'}`;
        elements.pageSummary.textContent = totalPages === 0
            ? 'Sin páginas'
            : `Página ${page + 1} de ${totalPages}`;
        elements.previous.disabled = page <= 0;
        elements.next.disabled = totalPages === 0 || page + 1 >= totalPages;
    }

    function buildQuery() {
        const params = new URLSearchParams({ page: String(page), size: String(PAGE_SIZE) });
        const actor = elements.actor.value.trim();
        const eventType = elements.eventType.value;
        const outcome = elements.outcome.value;
        const desde = elements.desde.value;
        const hasta = elements.hasta.value;
        if (actor) params.set('actor', actor);
        if (eventType) params.set('tipo', eventType);
        if (outcome) params.set('resultado', outcome);
        if (desde) params.set('desde', new Date(desde).toISOString());
        if (hasta) params.set('hasta', new Date(hasta).toISOString());
        return params;
    }

    async function loadPage() {
        if (requestController) requestController.abort();
        const controller = new AbortController();
        requestController = controller;
        elements.table.setAttribute('aria-busy', 'true');
        setExportDisabled(true);
        elements.counter.textContent = 'Cargando eventos…';
        elements.state.textContent = 'Cargando eventos…';
        renderMessage('Cargando eventos…', 'loading');

        try {
            const desde = elements.desde.value;
            const hasta = elements.hasta.value;
            if (desde && hasta && new Date(desde) > new Date(hasta)) {
                throw new Error('La fecha inicial debe ser anterior a la fecha final.');
            }
            const params = buildQuery();
            const response = await ApiClient.request(`/auditoria?${params}`, {
                signal: controller.signal
            });
            if (!response.ok) throw new Error(`La solicitud falló (HTTP ${response.status}).`);
            const data = await response.json();
            if (!data || !Array.isArray(data.content)) {
                throw new Error('La respuesta del servidor no tiene el formato esperado.');
            }
            currentContent = data.content;
            updatePagination(data);
            if (currentContent.length === 0) {
                renderMessage('No hay eventos que coincidan con los filtros.', 'empty');
            } else {
                renderRows(currentContent);
                elements.state.textContent = `${currentContent.length} eventos cargados.`;
            }
            setExportDisabled(currentContent.length === 0);
        } catch (error) {
            if (error.name === 'AbortError') return;
            currentContent = [];
            totalPages = 0;
            elements.counter.textContent = 'No se pudieron cargar los eventos';
            elements.pageSummary.textContent = 'Página no disponible';
            elements.previous.disabled = true;
            elements.next.disabled = true;
            setExportDisabled(true);
            renderMessage(error.message || 'Ocurrió un error al cargar los eventos.', 'error');
        } finally {
            if (requestController === controller) {
                elements.table.setAttribute('aria-busy', 'false');
            }
        }
    }

    function csvCell(value) {
        let text = displayValue(value);
        if (/^[=+\-@\t\r]/.test(text)) text = `'${text}`;
        return `"${text.replace(/"/g, '""')}"`;
    }

    function setExportDisabled(disabled) {
        elements.exportCsv.disabled = disabled;
        elements.exportTxt.disabled = disabled;
    }

    function exportCurrentPage(format) {
        if (currentContent.length === 0) return;
        const fields = [
            ['occurredAt', 'Fecha y hora (UTC)'],
            ['eventType', 'Evento'],
            ['outcome', 'Resultado'],
            ['actorIdentifier', 'Actor'],
            ['actorRole', 'Rol'],
            ['resourceType', 'Tipo de recurso'],
            ['resourceId', 'Identificador de recurso'],
            ['sourceIp', 'IP de origen']
        ];
        const now = new Date().toISOString();
        const csv = format === 'csv';
        const content = csv
            ? ['\uFEFF' + fields.map(([, label]) => csvCell(label)).join(','),
               ...currentContent.map(event => fields.map(([key]) => csvCell(event[key])).join(','))].join('\r\n')
            : [
                'SIGIR-BCRP | Bitácora de auditoría',
                'Generado (UTC) ' + now,
                'Página ' + (page + 1) + ' · ' + currentContent.length + ' eventos',
                '',
                ...currentContent.flatMap((event, index) => [
                    'Evento ' + (index + 1),
                    ...fields.map(([key, label]) => `${label}: ${displayValue(event[key]).replace(/\s+/g, ' ')}`),
                    ''
                ])
            ].join('\n');
        const blob = new Blob([content], { type: csv ? 'text/csv;charset=utf-8' : 'text/plain;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = `SIGIR_AUDITORIA_pagina_${page + 1}_${now.slice(0, 10)}.${format}`;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 0);
    }

    function resetFilters() {
        elements.actor.value = '';
        elements.eventType.value = '';
        elements.outcome.value = '';
        elements.desde.value = '';
        elements.hasta.value = '';
        page = 0;
        loadPage();
    }

    function initialize() {
        elements.body = document.getElementById('tableBodyAudit');
        elements.table = document.getElementById('auditTable');
        elements.actor = document.getElementById('auditActor');
        elements.eventType = document.getElementById('auditEventType');
        elements.outcome = document.getElementById('auditOutcome');
        elements.desde = document.getElementById('auditDesde');
        elements.hasta = document.getElementById('auditHasta');
        elements.counter = document.getElementById('auditTotalCounter');
        elements.pageSummary = document.getElementById('auditPageSummary');
        elements.previous = document.getElementById('auditPrevious');
        elements.next = document.getElementById('auditNext');
        elements.exportCsv = document.getElementById('btnExportarBitacoraCsv');
        elements.exportTxt = document.getElementById('btnExportarBitacoraTxt');
        elements.state = document.getElementById('auditStateMessage');

        elements.actor.addEventListener('input', () => {
            window.clearTimeout(actorDebounce);
            actorDebounce = window.setTimeout(() => { page = 0; loadPage(); }, 250);
        });
        [elements.eventType, elements.outcome, elements.desde, elements.hasta].forEach(control => {
            control.addEventListener('change', () => { page = 0; loadPage(); });
        });
        document.getElementById('btnResetFiltrosAuditoria').addEventListener('click', resetFilters);
        elements.previous.addEventListener('click', () => {
            if (page > 0) { page -= 1; loadPage(); }
        });
        elements.next.addEventListener('click', () => {
            if (page + 1 < totalPages) { page += 1; loadPage(); }
        });
        elements.exportCsv.addEventListener('click', () => exportCurrentPage('csv'));
        elements.exportTxt.addEventListener('click', () => exportCurrentPage('txt'));
        loadPage();
    }

    document.addEventListener('DOMContentLoaded', initialize);
})();
