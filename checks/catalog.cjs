const {JSDOM}=require('jsdom'),fs=require('fs'),assert=require('node:assert/strict')
const read=file=>fs.readFileSync(require('node:path').join(__dirname,'../app/src/main/assets',file),'utf8')
const {window:w}=new JSDOM(read('index.html'),{url:'https://local.test',runScripts:'dangerously'})
let errors=[]
w.addEventListener('error',e=>errors.push(e.message));w.alert=x=>errors.push(x);w.confirm=()=>true;w.scrollTo=()=>{};w.TextEncoder=TextEncoder;Object.defineProperty(w.crypto,'subtle',{value:crypto.subtle})
const $=s=>w.document.querySelector(s), many=s=>[...w.document.querySelectorAll(s)]
function click(t){let el=many('button').find(x=>x.textContent.trim()===t);assert.ok(el,t);el.click()}
function fill(s,v){$(s).value=v;$(s).dispatchEvent(new w.Event('input'))}
function ok(b,t){assert.ok(b,t);console.log('PASS',t)}
async function test(){
let el=w.document.createElement('script');el.textContent=read('data.js')+'\n'+read('app.js');w.document.body.append(el)
ok(many('article').length===55,'55 recipes')
fill('input','тауық, күріш');ok(many('article').length===3,'multi ingredient')
$('.heart').click();$('.card').click();click('+');ok($('.line b').textContent==='3','servings')
many('.star')[3].click();ok(many('.star')[3].textContent==='★','rating')
click('Бастау');ok($('#clock').textContent.includes(':'),'timer');click('Ⅱ');click('▶');click('×')
click('Аптаға жоспарлау');click('Жоспарға қосу');ok(many('select').length===21,'weekly plan')
click('Аптаның өнімдерін көру');ok(many('input').length===5,'shopping');$('input').click();ok($('.done')!==null,'checkbox');click('Белгілерді тазарту')
click('Профиль');fill('input','Жанель');click('Сақтау');ok($('h1').textContent==='Жанель','profile')
click('Админ панелі');fill('[name=pin]','123456');fill('[name=repeat]','123456');$('form').requestSubmit()
await new Promise(r=>setTimeout(r,350))
ok(many('section').length===55,'admin setup')
click('Жасыру');click('Көрсету');click('Өңдеу');fill('[name=titleText]','Паста');click('Сақтау');ok($('section b').textContent==='Паста','admin edit')
click('Өшіру');ok(many('section').length===54,'delete');click('Бастапқы рецепттерді қайтару');click('Шығу')
click('Кітап');click('+ Өз рецептіңді қос');fill('[name=titleText]','Сорпа');fill('[name=items]','Су: 500\nКартоп: 300');fill('[name=method]','Пісіру');click('Сақтау');ok($('h1').textContent==='Сорпа','create')
click('Өңдеу');fill('[name=titleText]','Сорпа 2');click('Сақтау');ok($('h1').textContent==='Сорпа 2','edit');click('Өшіру')
click('RU');click('☾');ok(w.document.body.classList.contains('dark')&&$('nav').textContent.includes('План'),'RU + dark')
assert.deepEqual(errors,[]);w.close()
}
test().catch(e=>{console.log(errors,e);process.exit(1)})
