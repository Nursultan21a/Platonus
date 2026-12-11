'use strict';
const $ = id => document.getElementById(id);
const titles = {dashboard:'Басты бет',students:'Студенттер',teachers:'Оқытушылар',courses:'Оқу пәндері',grades:'Бағалар журналы',transcript:'Транскрипт'};
const descriptions = {students:'Студенттер туралы ақпарат пен оқу топтары бір жерде.',teachers:'Оқу үдерісін бірге қалыптастыратын оқытушылар.',courses:'Осы семестрдегі пәндер, кредиттер және жауапты оқытушылар.',grades:'Академиялық нәтижелерді тіркеу және жаңарту.',transcript:'Студенттің пәндер бойынша нәтижелері мен кредиттік GPA көрсеткіші.'};
let data, currentPage = 'dashboard', selectedStudent = '', formType = '', toastTimer;
const filters = {students:{q:'',group:''},teachers:{q:''},courses:{q:''},grades:{q:'',studentId:'',courseId:''}};
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const icon = name => `<svg aria-hidden="true"><use href="/icons.svg#${name}"></use></svg>`;
const initials = name => String(name).trim().split(/\s+/).slice(0,2).map(x=>x[0]||'').join('').toUpperCase();
const number = value => new Intl.NumberFormat('kk-KZ',{maximumFractionDigits:1}).format(value);
const gpa = value => Number(value || 0).toFixed(2);
function kazakhDate() {
  const now = new Date();
  const months = ['қаңтар','ақпан','наурыз','сәуір','мамыр','маусым','шілде','тамыз','қыркүйек','қазан','қараша','желтоқсан'];
  return `${now.getDate()} ${months[now.getMonth()]} ${now.getFullYear()}`;
}
const scoreClass = value => value >= 90 ? '' : value >= 80 ? 'medium' : value >= 60 ? 'low' : 'fail';
const scoreBadge = value => value == null ? '<span class="table-muted">—</span>' : `<span class="score ${scoreClass(value)}">${number(value)}</span>`;
const personCell = (name, secondary) => `<div class="person-cell"><span class="avatar">${esc(initials(name))}</span><div class="table-name">${esc(name)}<small>${esc(secondary)}</small></div></div>`;
const empty = (message='Жазба табылмады') => `<div class="empty"><strong>${message}</strong>Жаңа жазба қосыңыз немесе іздеу шартын өзгертіңіз.</div>`;
const actionDelete = (type,id) => `<button class="icon-button danger" data-delete="${type}" data-id="${esc(id)}" aria-label="Жазбаны өшіру" title="Өшіру">${icon('delete')}</button>`;

async function request(path, method='GET', values) {
  const response = await fetch('/api/' + path, {method, headers:{'Content-Type':'application/x-www-form-urlencoded','X-Platonus':'1'},body:values ? new URLSearchParams(values) : undefined});
  const result = await response.json();
  if (!response.ok) throw new Error(result.error || 'Сұраныс орындалмады');
  return result;
}

async function refresh() {
  data = await request('state');
  if (!data.students.some(s=>s.id===selectedStudent)) selectedStudent = data.students[0]?.id || '';
  $('navStudents').textContent = data.students.length;
  render();
}

function toast(message, error=false) {
  clearTimeout(toastTimer);
  $('toast').textContent = message;
  $('toast').className = 'toast' + (error?' error':'');
  $('toast').hidden = false;
  toastTimer = setTimeout(()=>$('toast').hidden=true,5000);
}

function heading(page, action='') {
  return `<div class="page-heading"><div><span class="eyebrow">АКАДЕМИЯЛЫҚ КЕҢІСТІК</span><h1>${titles[page]}</h1><p>${descriptions[page] || ''}</p></div>${action}</div>`;
}
function addButton(type,label) { return `<button class="button" data-add="${type}">${icon('plus')}${label}</button>`; }
function studentOptions(all=false) {return (all?'<option value="">Барлық студенттер</option>':'')+data.students.map(s=>`<option value="${esc(s.id)}">${esc(s.name)} · ${esc(s.studentID)}</option>`).join('');}
function courseOptions(all=false) {return (all?'<option value="">Барлық пәндер</option>':'')+data.courses.map(c=>`<option value="${esc(c.id)}">${esc(c.name)}</option>`).join('');}
function studentSelect(id='studentPicker') {return `<label class="sr-only" for="${id}">Студентті таңдау</label><select id="${id}" class="filter-select">${studentOptions()}</select>`;}
function stat(label,value,suffix,note,symbol) {
  return `<article class="stat"><div class="stat-top"><span>${label}</span><span class="stat-icon">${icon(symbol)}</span></div><div class="stat-value">${value} <small>${suffix}</small></div><div class="stat-note">${note}</div></article>`;
}

function dashboard() {
  const student = data.students.find(s=>s.id===selectedStudent);
  const studentGrades = data.grades.filter(g=>g.studentId===selectedStudent);
  const creditSum = data.courses.reduce((sum,c)=>sum+c.credits,0);
  const scores = [90,80,70,60,0].map((minimum,index)=>studentGrades.filter(g=>g.score>=minimum && (index===0 || g.score<[90,80,70,60,0][index-1])).length);
  const max = Math.max(...scores,1);
  const recent = [...data.grades].sort((a,b)=>b.date.localeCompare(a.date)).slice(0,4);
  return `<div class="page-heading"><div><span class="eyebrow">ОҚУ ҮДЕРІСІНЕ ШОЛУ</span><h1>Басты бет</h1><p>Академиялық жетістіктеріңізге бір қадам жақынырақ.</p></div><span class="date-chip">${icon('calendar')}${esc(kazakhDate())}</span></div>
  <section class="welcome"><div><span class="eyebrow">ЖАҢА БІЛІМ. ЖАҢА МҮМКІНДІКТЕР.</span><h2>${student?'Сәлем, '+esc(student.name.split(' ')[0])+'!':'Академиялық кеңістікке қош келдіңіз!'}</h2><p>Пәндеріңізді бақылаңыз, нәтижелеріңізді бағалаңыз.<br>Барлық маңызды ақпарат — бір кеңістікте.</p><span class="welcome-tag">${icon('check')}Күзгі семестр · 2026–2027 оқу жылы</span></div><div class="welcome-art" aria-hidden="true"><div class="art-ring"></div><div class="art-book">${icon('book')}</div><div class="art-square">${icon('spark')}</div><div class="art-dot"></div></div></section>
  <section class="stats" aria-label="Негізгі көрсеткіштер">${stat('Орташа GPA',gpa(student?.gpa),'/ 4.00',studentGrades.length?'<span class="green">'+studentGrades.length+' бағаланған пән</span>':'Әзірге баға енгізілмеген','chart')}${stat('Оқу пәндері',data.courses.length,'пән','Ағымдағы пәндер каталогі','book')}${stat('Жалпы кредит',creditSum,'кредит','Каталогтегі пәндер бойынша','transcript')}${stat('Студенттер',data.students.length,'студент',data.groups.length+' оқу тобы бойынша','students')}</section>
  <div class="dashboard-grid"><section class="card"><div class="card-head"><div><h2>Семестр пәндері</h2><p class="card-subtitle">${student?esc(student.name)+' · '+esc(student.group):'Пәндерге шолу'}</p></div><a class="text-button" href="#courses">Барлық пәндер</a></div><div class="table-wrap"><table><thead><tr><th>ПӘН АТАУЫ</th><th>КРЕДИТ</th><th>БАҒА</th></tr></thead><tbody>${data.courses.map((c,i)=>{const grade=studentGrades.find(g=>g.courseId===c.id);return `<tr><td><div class="subject-cell"><span class="subject-icon ${['','blue','purple'][i%3]}">${icon('book')}</span><div class="table-name">${esc(c.name)}<small>${esc(c.code)}</small></div></div></td><td>${c.credits}</td><td>${scoreBadge(grade?.score)}</td></tr>`;}).join('')}</tbody></table></div>${!data.courses.length?empty('Пәндер әзірге жоқ'):''}<div class="card-footer"><span>${data.courses.length} пән · ${creditSum} кредит</span><a class="text-button" href="#transcript">Транскриптті көру</a></div></section>
  <div class="stack"><section class="card"><div class="card-head"><div><h2>Бағалар үлестірімі</h2><p class="card-subtitle">Таңдалған студент бойынша</p></div><span class="chip green">Күзгі семестр</span></div><div class="chart"><div class="chart-top"><strong>${studentGrades.length}</strong><small>бағаланған пән</small></div><div class="bars">${scores.map((count,i)=>`<div class="bar-column"><span>${count}</span><div class="vbar h${Math.round(count/max*8)*10} ${i===scores.indexOf(Math.max(...scores))?'strong':''}" role="img" aria-label="${['A','B','C','D','F'][i]}: ${count} пән"></div></div>`).join('')}</div><div class="chart-labels">${['A','B','C','D','F'].map(t=>'<span>'+t+'</span>').join('')}</div><div class="legend">A: 90+ · B: 80+ · C: 70+ · D: 60+ · F: &lt;60</div></div></section>
  <section class="card"><div class="card-head"><div><h2>Соңғы бағалар</h2><p class="card-subtitle">Журналдағы соңғы нәтижелер</p></div><a href="#grades" class="text-button">Журнал</a></div><div class="mini-list">${recent.map(g=>`<div class="mini-item"><span class="avatar">${esc(initials(g.student))}</span><div><strong>${esc(g.student)}</strong><small>${esc(g.code)} · ${esc(g.date)}</small></div>${scoreBadge(g.score)}</div>`).join('') || '<div class="muted">Бағалар жоқ</div>'}</div></section></div></div>`;
}

function toolbar(page,extra='') {
  return `<div class="toolbar"><div class="search-box">${icon('search')}<label class="sr-only" for="search">Іздеу</label><input id="search" data-search="${page}" placeholder="Іздеу…" value="${esc(filters[page].q)}"></div>${extra}</div>`;
}
function matches(values,q) {return values.join(' ').toLocaleLowerCase().includes(q.trim().toLocaleLowerCase());}
function studentsResults() {
  const f=filters.students, students=data.students.filter(s=>matches([s.name,s.studentID,s.group,s.email],f.q)&&(!f.group||s.groupId===f.group));
  if(!students.length)return empty();
  return `<div class="table-wrap"><table><thead><tr><th>СТУДЕНТ</th><th>СТУДЕНТ №</th><th>ОҚУ ТОБЫ</th><th>ТҮСКЕН ЖЫЛЫ</th><th>GPA</th><th>ӘРЕКЕТ</th></tr></thead><tbody>${students.map(s=>`<tr><td>${personCell(s.name,s.email||'Email көрсетілмеген')}</td><td class="table-muted">${esc(s.studentID)}</td><td><span class="chip">${esc(s.group)}</span></td><td class="table-muted">${s.year}</td><td><strong class="green">${gpa(s.gpa)}</strong></td><td><div class="actions"><button class="icon-button" data-transcript="${esc(s.id)}" aria-label="Транскриптті көру" title="Транскрипт">${icon('transcript')}</button>${actionDelete('students',s.id)}</div></td></tr>`).join('')}</tbody></table></div>`;
}
function studentsPage() {
  return heading('students',addButton('students','Студент қосу'))+`<section class="card"><div class="card-head"><div><h2>Барлық студенттер <span class="entry-count">${data.students.length}</span></h2><p class="card-subtitle">${data.groups.length} оқу тобы бойынша</p></div><span class="chip green">Белсенді тізім</span></div>${toolbar('students',`<label class="sr-only" for="groupFilter">Топ бойынша сүзу</label><select id="groupFilter" class="filter-select"><option value="">Барлық топтар</option>${data.groups.map(g=>`<option value="${esc(g.id)}">${esc(g.name)}</option>`).join('')}</select>`)}<div id="results">${studentsResults()}</div><div class="card-footer"><span>Мәліметтер жергілікті файлда сақталады</span><span>${data.students.length} студент</span></div></section>`;
}
function teachersResults() {
  const teachers=data.teachers.filter(t=>matches([t.name,t.department,t.teacherID],filters.teachers.q));
  return teachers.length?`<div class="teacher-grid">${teachers.map(t=>`<article class="card teacher-card"><span class="avatar">${esc(initials(t.name))}</span><h3>${esc(t.name)}</h3><p>${esc(t.position)}<br>${esc(t.department)}</p><small>${esc(t.email||'Email көрсетілмеген')}</small><div class="teacher-detail"><span class="chip">${data.courses.filter(c=>c.teacherId===t.id).length} пән · ${esc(t.teacherID)}</span>${actionDelete('teachers',t.id)}</div></article>`).join('')}</div>`:empty();
}
function teachersPage() {return heading('teachers',addButton('teachers','Оқытушы қосу'))+`<section class="card filter-card">${toolbar('teachers')}</section><div id="results" class="spaced">${teachersResults()}</div>`;}
function coursesResults() {
  const courses=data.courses.filter(c=>matches([c.name,c.code,c.teacher],filters.courses.q));
  return courses.length?`<div class="course-grid">${courses.map((c,i)=>`<article class="card course-card"><div class="course-top"><span class="subject-icon ${['','blue','purple'][i%3]}">${icon('book')}</span><span class="chip">${c.credits} кредит</span></div><h3>${esc(c.name)}</h3><div class="course-code">${esc(c.code)}</div><div class="course-detail"><strong>${esc(c.teacher)}</strong>${actionDelete('courses',c.id)}</div></article>`).join('')}</div>`:empty();
}
function coursesPage() {return heading('courses',addButton('courses','Пән қосу'))+`<section class="card filter-card">${toolbar('courses')}</section><div id="results" class="spaced">${coursesResults()}</div>`;}
function gradesResults() {
  const f=filters.grades, grades=[...data.grades].reverse().filter(g=>(!f.studentId||g.studentId===f.studentId)&&(!f.courseId||g.courseId===f.courseId)&&matches([g.student,g.course,g.code,g.group],f.q));
  if(!grades.length)return empty('Бағалар табылмады');
  return `<div class="table-wrap"><table><thead><tr><th>СТУДЕНТ</th><th>ПӘН</th><th>БАҒА</th><th>GPA БАЛЛЫ</th><th>КҮНІ</th><th>ӘРЕКЕТ</th></tr></thead><tbody>${grades.map(g=>`<tr><td>${personCell(g.student,g.group)}</td><td class="table-name">${esc(g.course)}<small>${esc(g.code)}</small></td><td>${scoreBadge(g.score)}</td><td>${gpa(g.points)}</td><td class="table-muted">${esc(g.date)}</td><td><div class="actions"><button class="icon-button" data-edit-grade="${esc(g.id)}" aria-label="Бағаны өзгерту" title="Өзгерту">${icon('edit')}</button>${actionDelete('grades',g.id)}</div></td></tr>`).join('')}</tbody></table></div><div class="journal-summary"><span>Жазба саны: <strong>${grades.length}</strong></span><span>Баға аралығы: <strong>0–100</strong></span></div>`;
}
function gradesPage() {
  return heading('grades',addButton('grades','Баға енгізу'))+`<section class="card"><div class="card-head"><div><h2>Бағалар журналы <span class="entry-count">${data.grades.length}</span></h2><p class="card-subtitle">Бір студент пен бір пәнге — бір қорытынды баға</p></div></div>${toolbar('grades',`<label class="sr-only" for="studentFilter">Студент бойынша сүзу</label><select id="studentFilter" class="filter-select">${studentOptions(true)}</select><label class="sr-only" for="courseFilter">Пән бойынша сүзу</label><select id="courseFilter" class="filter-select">${courseOptions(true)}</select>`)}<div id="results">${gradesResults()}</div></section>`;
}

function transcriptPage() {
  const student=data.students.find(s=>s.id===selectedStudent);
  const controls=`<div class="transcript-controls">${studentSelect()}${student?`<a class="button" href="/api/transcript.csv?studentId=${encodeURIComponent(student.id)}">${icon('download')}CSV жүктеу</a>`:''}</div>`;
  if(!student)return heading('transcript',controls)+empty('Алдымен студент қосыңыз');
  const grades=data.grades.filter(g=>g.studentId===student.id),credits=grades.reduce((s,g)=>s+g.credits,0);
  return heading('transcript',controls)+`<div class="transcript-top"><section class="card student-profile"><span class="avatar">${esc(initials(student.name))}</span><div><span class="eyebrow">АКАДЕМИЯЛЫҚ ТРАНСКРИПТ</span><h2>${esc(student.name)}</h2><p>${esc(student.email||'Email көрсетілмеген')}</p><div class="profile-tags"><span class="chip">${esc(student.studentID)}</span><span class="chip green">${esc(student.group)}</span><span class="chip">${student.year} жылдан</span></div></div></section><section class="card gpa-card"><span class="eyebrow">КРЕДИТТІК ОРТАША БАЛЛ</span><div class="big-gpa">${gpa(student.gpa)} <small>/ 4.00</small></div><p>${grades.length} пән · ${credits} бағаланған кредит</p></section></div>
  <section class="card"><div class="card-head"><div><h2>Академиялық нәтижелер</h2><p class="card-subtitle">Күзгі семестр · Қорытынды бағалар</p></div><span class="chip green">${grades.length} пән</span></div>${grades.length?`<div class="table-wrap"><table><thead><tr><th>ПӘН КОДЫ</th><th>ПӘН АТАУЫ</th><th>КРЕДИТ</th><th>БАҒА</th><th>GPA БАЛЛЫ</th><th>САЛМАҚТАЛҒАН БАЛЛ</th></tr></thead><tbody>${grades.map(g=>`<tr><td class="table-muted">${esc(g.code)}</td><td class="table-name">${esc(g.course)}</td><td>${g.credits}</td><td>${scoreBadge(g.score)}</td><td>${gpa(g.points)}</td><td>${gpa(g.points*g.credits)}</td></tr>`).join('')}</tbody></table></div>`:empty('Студентке баға әлі енгізілмеген')}<div class="card-footer"><span>Жалпы кредит: <strong>${credits}</strong></span><strong class="green">GPA: ${gpa(student.gpa)}</strong></div><div class="info-note">GPA = Σ (баға баллы × кредит) / Σ кредит. Оқу моделінің шкаласы: 90–100 → 4.0; 80–&lt;90 → 3.0; 70–&lt;80 → 2.0; 60–&lt;70 → 1.0; 0–&lt;60 → 0.0. Баға енгізілмеген пәндер есепке қосылмайды.</div></section>`;
}

function render() {
  if(!data)return;
  const requested=location.hash.slice(1);
  currentPage=titles[requested]?requested:'dashboard';
  document.querySelectorAll('[data-nav]').forEach(a=>{a.classList.toggle('active',a.dataset.nav===currentPage);if(a.dataset.nav===currentPage)a.setAttribute('aria-current','page');else a.removeAttribute('aria-current');});
  $('breadcrumbTitle').textContent=titles[currentPage];
  document.title=titles[currentPage]+' · Platonus';
  const pages={dashboard,students:studentsPage,teachers:teachersPage,courses:coursesPage,grades:gradesPage,transcript:transcriptPage};
  $('content').innerHTML=pages[currentPage]();
  if($('studentPicker'))$('studentPicker').value=selectedStudent;
  if($('groupFilter'))$('groupFilter').value=filters.students.group;
  if($('studentFilter'))$('studentFilter').value=filters.grades.studentId;
  if($('courseFilter'))$('courseFilter').value=filters.grades.courseId;
}
function renderResults(){const renderers={students:studentsResults,teachers:teachersResults,courses:coursesResults,grades:gradesResults};if($('results'))$('results').innerHTML=renderers[currentPage]();}

function field(name,label,type='text',value='',extra='',wide=false) {
  return `<div class="field ${wide?'full':''}"><label for="field-${name}">${label}</label><input id="field-${name}" name="${name}" type="${type}" value="${esc(value)}" maxlength="160" ${extra}></div>`;
}
function selectField(name,label,options,wide=false){return `<div class="field ${wide?'full':''}"><label for="field-${name}">${label}</label><select id="field-${name}" name="${name}" required>${options}</select></div>`;}
function nextNumber(type,prefix,key){let i=1;while(data[type].some(x=>x[key]===prefix+String(i).padStart(3,'0')))i++;return prefix+String(i).padStart(3,'0');}

function openForm(type,initial={}) {
  if(type==='courses'&&!data.teachers.length){toast('Алдымен оқытушы қосыңыз',true);return;}
  if(type==='grades'&&(!data.students.length||!data.courses.length)){toast('Алдымен студент пен пән қосыңыз',true);return;}
  formType=type;
  const names={students:'Студент қосу',teachers:'Оқытушы қосу',courses:'Пән қосу',grades:initial.id?'Бағаны өзгерту':'Баға енгізу'};
  $('dialogTitle').textContent=names[type];$('formError').textContent='';
  let fields='';
  if(type==='students')fields=field('name','Аты-жөні','text','','required',true)+field('studentID','Студент нөмірі','text',nextNumber('students','S','studentID'),'required')+field('group','Оқу тобы','text','ИС-24-09К','required')+field('age','Жасы','number',19,'min="0" max="120" required')+field('year','Оқуға түскен жылы','number',new Date().getFullYear(),'min="2000" max="2100" required')+field('email','Email (міндетті емес)','email','','',true);
  if(type==='teachers')fields=field('name','Аты-жөні','text','','required',true)+field('teacherID','Оқытушы нөмірі','text',nextNumber('teachers','T','teacherID'),'required')+field('age','Жасы','number',35,'min="0" max="120" required')+field('department','Кафедра','text','','required')+field('position','Лауазымы','text','Оқытушы','required')+field('email','Email (міндетті емес)','email','','',true);
  if(type==='courses')fields=field('name','Пән атауы','text','','required',true)+field('code','Пән коды','text','','required')+field('credits','Кредит саны','number',5,'min="1" max="30" required')+selectField('teacherId','Жауапты оқытушы',data.teachers.map(t=>`<option value="${esc(t.id)}">${esc(t.name)}</option>`).join(''),true);
  if(type==='grades')fields=selectField('studentId','Студент',studentOptions(),true)+selectField('courseId','Пән',courseOptions(),true)+field('score','Қорытынды баға (0–100)','number',initial.score??'','min="0" max="100" step="0.1" required',true)+'<div class="field full"><small>Таңдалған студентке осы пәннің бағасы бар болса, жаңа мәнмен жаңартылады.</small></div>';
  $('formFields').innerHTML=fields;
  if(type==='grades'){$('field-studentId').value=initial.studentId||selectedStudent||data.students[0].id;if(initial.courseId)$('field-courseId').value=initial.courseId;}
  $('editDialog').showModal();
}

$('editForm').addEventListener('submit',async event=>{
  event.preventDefault();$('submitForm').disabled=true;$('formError').textContent='';
  try{await request(formType,'POST',Object.fromEntries(new FormData(event.target)));$('editDialog').close();await refresh();toast('Мәлімет сәтті сақталды');}
  catch(error){$('formError').textContent=error.message;}
  finally{$('submitForm').disabled=false;}
});
$('closeDialog').addEventListener('click',()=>$('editDialog').close());
$('cancelDialog').addEventListener('click',()=>$('editDialog').close());
$('menuToggle').addEventListener('click',()=>{$('sidebar').classList.toggle('open');$('menuToggle').setAttribute('aria-expanded',$('sidebar').classList.contains('open'));});

$('content').addEventListener('input',event=>{const page=event.target.dataset.search;if(page){filters[page].q=event.target.value;renderResults();}});
$('content').addEventListener('change',event=>{
  if(event.target.id==='groupFilter'){filters.students.group=event.target.value;renderResults();}
  if(event.target.id==='studentFilter'){filters.grades.studentId=event.target.value;renderResults();}
  if(event.target.id==='courseFilter'){filters.grades.courseId=event.target.value;renderResults();}
  if(event.target.id==='studentPicker'){selectedStudent=event.target.value;render();}
});
$('content').addEventListener('click',async event=>{
  const add=event.target.closest('[data-add]');if(add){openForm(add.dataset.add);return;}
  const view=event.target.closest('[data-transcript]');if(view){selectedStudent=view.dataset.transcript;location.hash='transcript';render();return;}
  const edit=event.target.closest('[data-edit-grade]');if(edit){openForm('grades',data.grades.find(g=>g.id===edit.dataset.editGrade));return;}
  const remove=event.target.closest('[data-delete]');
  if(remove){
    const linked=remove.dataset.delete==='students'?data.grades.filter(g=>g.studentId===remove.dataset.id).length:0;
    if(!confirm(linked?`Студент пен оған тиесілі ${linked} бағаны өшіреміз бе?`:'Бұл жазбаны өшіреміз бе?'))return;
    remove.disabled=true;
    try{await request(remove.dataset.delete+'?id='+encodeURIComponent(remove.dataset.id),'DELETE');await refresh();toast('Жазба өшірілді');}
    catch(error){toast(error.message,true);remove.disabled=false;}
  }
  if(event.target.closest('[data-retry]'))boot();
});
window.addEventListener('hashchange',()=>{$('sidebar').classList.remove('open');render();window.scrollTo(0,0);});
async function boot(){try{await refresh();}catch(error){$('content').innerHTML=`<div class="error-state"><h2>Сервермен байланыс орнамады</h2><p>${esc(error.message)}</p><p>IntelliJ-де Main бағдарламасы қосылып тұрғанын тексеріңіз.</p><button class="button secondary" data-retry>Қайта көру</button></div>`;}}
boot();
