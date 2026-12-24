
const $=id=>document.getElementById(id), categories=['Heart','Liver','Brain','Lungs','Stomach','Cancer','Kidney'];
function el(tag,text,cls){const n=document.createElement(tag);if(text!==undefined)n.textContent=text;if(cls)n.className=cls;return n;}
for(const s of document.querySelectorAll('.categories'))for(const c of categories)s.add(new Option(c,c));
function tab(out){$('diagnostics').hidden=out;$('outcomes').hidden=!out;$('diagTab').setAttribute('aria-selected',!out);$('outTab').setAttribute('aria-selected',out);refresh().catch(showError)}
$('diagTab').onclick=()=>tab(false);$('outTab').onclick=()=>tab(true);
async function api(path,options){const r=await fetch((['127.0.0.1','localhost'].includes(location.hostname)&&location.port==='5500'?'http://127.0.0.1:8080':'')+'/api/'+path,{cache:'no-store',...options});const contentType=r.headers.get('content-type')||'';if(!contentType.toLowerCase().includes('application/json'))throw Error(`Expected JSON from ${r.url}, but received ${contentType||'no content type'} (HTTP ${r.status}). Open http://localhost:8080/ directly; do not use Live Server or open index.html as a file.`);const data=await r.json();if(!r.ok)throw Error(data.error||'Request failed');return data;}
function showError(e){$('message').className='error';if(!$('outcomeChart').querySelector('.outcome-col'))$('outcomeChart').textContent='Outcome data unavailable. Connect the Java API to load records.';$('message').textContent=e instanceof TypeError ? 'API unavailable. Start the Java server and open http://localhost:8080.' : e.message;}
function row(target,values){const tr=el('tr');for(const v of values)tr.append(el('td',v));target.append(tr);return tr;}
function empty(target,cols){const tr=el('tr'),td=el('td','No records');td.colSpan=cols;tr.append(td);target.append(tr);}
let refreshVersion=0;
async function refresh(){const version=++refreshVersion;const [patients,health,events]=await Promise.all([api('results'),api('health-summary'),api('events')]);if(version!==refreshVersion)return;
$('welcomePatients').textContent=patients.length+' registered patients'; const tests=patients.reduce((a,p)=>a+p.tests,0),abnormal=patients.reduce((a,p)=>a+p.abnormal,0),normal=tests-abnormal;
$('metrics').replaceChildren();for(const [label,value] of [['Total Patients',patients.length],['Total Tests',tests],['Normal Results',normal],['Abnormal Results',abnormal],['Normal-range %',tests?(100*normal/tests).toFixed(1)+'%':'No data']]){const d=el('div',undefined,'metric');d.append(el('span',label),el('strong',value));$('metrics').append(d);}
$('chart').replaceChildren();$('categoryRows').replaceChildren();for(const h of health){const col=el('div',undefined,'barcol'),track=el('div',undefined,'track'),bar=el('div',undefined,'bar');bar.style.height=(h.score??0)+'%';bar.append(el('span',h.score===null?'No data':h.score+'%'));track.append(bar);col.append(track,el('div',h.category,'category'));$('chart').append(col);row($('categoryRows'),[h.category,h.tests,h.normal,h.tests-h.normal,h.score===null?'No data':h.score+'%']);}
$('chartNote').textContent='Based on '+health.reduce((a,h)=>a+h.tests,0)+' categorized test results. Categories with no tests are marked No data.';
$('patientRows').replaceChildren();const select=$('eventPatient'),previous=select.value;select.replaceChildren(new Option('Select patient',''));for(const p of patients){const tr=row($('patientRows'),[p.id,p.name,p.tests,p.tests-p.abnormal,p.abnormal]),td=el('td'),b=el('button','View report');b.onclick=()=>viewReport(p).catch(showError);td.append(b);tr.append(td);select.add(new Option(p.id+' — '+p.name,p.id));}filterPatients();if(!patients.length)empty($('patientRows'),6);if([...select.options].some(o=>o.value===previous))select.value=previous;
renderOutcomes(events);$('eventRows').replaceChildren();for(const e of events)row($('eventRows'),[e.category,e.admit,e.operation,e.success,e.fail,e.death]);}
async function viewReport(p){const data=await api('results?id='+encodeURIComponent(p.id));$('reportTitle').textContent='Patient report — '+p.name+' (#'+p.id+')';$('reportRows').replaceChildren();for(const r of data){const tr=row($('reportRows'),[r.organ,r.test,r.value,r.status]);tr.lastChild.className='status '+(r.status==='NORMAL'?'normal':'abnormal');}if(!data.length)empty($('reportRows'),4);$('report').showModal();}
$('closeReport').onclick=()=>$('report').close();
function bindForm(id,path){const form=$(id);form.onsubmit=async e=>{e.preventDefault();const button=form.querySelector('button');button.disabled=true;$('message').textContent='';try{const body=new URLSearchParams(new FormData(form));if(id==='testForm'&&Number(body.get('min'))>Number(body.get('max')))throw Error('Normal min must not exceed normal max.');await api(path,{method:'POST',body});form.reset();$('message').className='';$('message').textContent='Saved successfully.';try{await refresh()}catch(err){showError(new Error('Saved, but refresh failed: '+err.message));}}catch(err){showError(err)}finally{button.disabled=false}};}
bindForm('testForm','results');bindForm('eventForm','events');refresh().catch(showError);

function filterPatients(){const q=$('patientSearch').value.trim().toLowerCase();for(const tr of $('patientRows').rows){tr.hidden=tr.cells.length>1&&!((tr.cells[0].textContent+' '+tr.cells[1].textContent).toLowerCase().includes(q));}}
$('patientSearch').addEventListener('input',filterPatients);

document.querySelector('.date-line').textContent=new Intl.DateTimeFormat('en-IN',{dateStyle:'full'}).format(new Date());
$('addTab').onclick=()=>tab(false);
for(const b of document.querySelectorAll('[data-view]'))b.onclick=()=>{document.querySelectorAll('[data-view]').forEach(x=>x.classList.toggle('active',x===b));const v=b.dataset.view;tab(v!=='diag');if(v==='patients'||v==='events')$(v+'Section').scrollIntoView({behavior:'smooth'});else window.scrollTo({top:0,behavior:'smooth'});};

function renderOutcomes(events){
 const chart=$('outcomeChart'); chart.replaceChildren();
 const types=[['Success / Saved','success'],['Failed','fail'],['Death','death']];
 const totals=types.map(([label,key])=>({label,key,count:events.reduce((sum,e)=>sum+Number(e[key]||0),0)}));
 const max=Math.max(1,...totals.map(t=>t.count));
 for(const t of totals){const col=el('div',undefined,'outcome-col'),track=el('div',undefined,'outcome-track'),bar=el('div',undefined,'outcome-bar '+t.key);bar.style.height=(100*t.count/max)+'%';bar.setAttribute('aria-hidden','true');track.append(bar);col.append(el('strong',t.count,'outcome-value'),track,el('span',t.label,'outcome-label'));chart.append(col);}
 $('outcomeNote').textContent='Total recorded outcome events: '+totals.reduce((s,t)=>s+t.count,0)+'. Counts are events, not unique patients.';
}
