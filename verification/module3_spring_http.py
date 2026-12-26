"""Real form-login/CSRF workflow plus disposable H2 restart validation (stdlib only)."""
from pathlib import Path
import http.cookiejar, html, json, os, re, subprocess, tempfile, time, urllib.request, urllib.parse, urllib.error
ROOT=Path(__file__).resolve().parents[1]
BASE='http://127.0.0.1:18081'
java=str(Path(os.environ['JAVA_HOME'])/'bin/java') if 'JAVA_HOME' in os.environ else 'java'
data=Path(tempfile.mkdtemp(prefix='autocare-team-module3-'))/'database'
cmd=[java,'-jar',str(ROOT/'spring-boot-app/target/autocare-workshop-0.0.1-SNAPSHOT.jar'),'--server.port=18081','--spring.datasource.url=jdbc:h2:file:'+str(data)+';DB_CLOSE_DELAY=-1','--spring.jpa.hibernate.ddl-auto=update']
clients={}
passwords={'advisor@example.com':'advisor123','ahmad@example.com':'customer123','tech1@example.com':'mechanic123','tech2@example.com':'mechanic123'}
def request(opener,path,body=None,headers=None,expected=200):
    req=urllib.request.Request(BASE+path,data=body,headers=headers or {})
    try:
        with opener.open(req,timeout=8) as r:status=r.status;result=r.read().decode()
    except urllib.error.HTTPError as e:status=e.code;result=e.read().decode()
    assert status==expected,(path,status,result[:600]);return result

def token(page):
    m=re.search(r'<input[^>]*name="_csrf"[^>]*value="([^"]+)"',page)
    assert m,'No CSRF field';return html.unescape(m.group(1))

def client(email):
    if email not in clients:
        o=urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        for _ in range(50):
            csrf=token(request(o,'/login'))
            page=request(o,'/login',urllib.parse.urlencode({'username':email,'password':passwords[email],'_csrf':csrf}).encode(),{'Content-Type':'application/x-www-form-urlencoded'})
            if 'Log out' in page:break
            time.sleep(.1)
        else:raise AssertionError('Form login failed for '+email)
        clients[email]=o
    return clients[email]

def call(email,path,body=None,expected=200):
    o=client(email);headers={}
    if body is not None:
        page='/my/work-orders' if email=='ahmad@example.com' else '/work-orders'
        headers={'Content-Type':'application/json','X-CSRF-TOKEN':token(request(o,page))}
    return request(o,path,json.dumps(body).encode() if body is not None else None,headers,expected)

def start(log):
    p=subprocess.Popen(cmd,cwd=ROOT,stdout=log,stderr=subprocess.STDOUT)
    try:
        for _ in range(200):
            if p.poll() is not None:raise AssertionError('Spring startup failed; see log')
            try:request(urllib.request.build_opener(),'/login');return p
            except (OSError,urllib.error.URLError):time.sleep(.1)
        raise AssertionError('Spring startup timed out')
    except BaseException:p.terminate();p.wait(timeout=20);raise

with open(ROOT/'verification/module3-spring-http.log','w') as log:
    p=start(log)
    try:
        vehicles=json.loads(call('advisor@example.com','/api/vehicles'))['content'];vehicle=next(v for v in vehicles if v['licensePlate']=='VKA8821')
        service=json.loads(call('advisor@example.com','/api/service-types'))['content'][0]
        wo=json.loads(call('advisor@example.com','/api/work-orders',{'vehicleId':vehicle['id'],'notes':'Integrated Module 3 HTTP smoke'},201));id=wo['id'];path=f'/api/work-orders/{id}'
        call('advisor@example.com',path+'/items',{'serviceTypeId':service['id'],'quantity':1})
        call('advisor@example.com',path+'/quotation',{'diagnosis':'Inspect oil condition','amount':150,'specialization':'GENERAL'})
        owner=json.loads(call('advisor@example.com','/api/customers'))['content'];owner=next(c for c in owner if c['email']=='ahmad@example.com')['id']
        call('ahmad@example.com',path+'/approval',{'customerId':owner,'accepted':True})
        assigned=json.loads(call('advisor@example.com',path+'/auto-assign',{}));mechanic=assigned['mechanicId']
        call('advisor@example.com',path+'/status',{'status':'IN_PROGRESS'})
        call('tech1@example.com',path+'/clock-in',{'mechanicId':mechanic})
        call('tech1@example.com',path+'/clock-out',{'mechanicId':mechanic})
        call('tech1@example.com',path+'/submit-quality',{})
        # Inspector identity is server-linked; the H2 fixture links the remaining GENERAL mechanic.
        mechanics=json.loads(call('advisor@example.com','/api/mechanics'))['content'];inspector=next(m['id'] for m in mechanics if m['specialization']=='GENERAL' and m['id']!=mechanic)
        call('tech2@example.com',path+'/quality-check',{'inspectorId':inspector,'passed':True,'notes':'Independent road test passed'})
        assert 'COMPLETED' in call('ahmad@example.com',f'/my/work-orders/{id}')
        assert 'COMPLETED' in call('advisor@example.com',f'/work-orders/{id}')
    finally:p.terminate();p.wait(timeout=20)
    clients.clear();p=start(log)
    try:
        result=json.loads(call('ahmad@example.com',path))
        assert result['status']=='COMPLETED' and result['workflow']['approved'] and len(result['workflow']['sessions'])==1
        print('PASS: team form logins, CSRF-protected workflow, shared pages, and state survives file-H2 JVM restart')
    finally:p.terminate();p.wait(timeout=20)
