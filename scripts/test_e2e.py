"""Vérification réelle HTTP + navigateur (Python 3 et Playwright)."""
import json, urllib.request, urllib.parse, urllib.error, http.cookiejar, pathlib, os, time
from playwright.sync_api import sync_playwright, expect
ROOT=pathlib.Path(__file__).resolve().parents[1]
CAP=ROOT/'docs'/'captures';CAP.mkdir(parents=True,exist_ok=True)
URL=os.environ.get('TEST_URL','http://127.0.0.1:8080')
checks=[]
def ok(name): checks.append(name);print('PASS | '+name,flush=True)
class Client:
 def __init__(self):self.o=urllib.request.build_opener(urllib.request.ProxyHandler({}),urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
 def request(self,path,method='GET',payload=None,expected=200,csrf=True):
  headers={}
  if method!='GET' and csrf:
   t=self.request('/api/csrf');headers[t['header']]=t['token']
  if payload is not None:
   if isinstance(payload,dict):payload=json.dumps(payload).encode();headers['Content-Type']='application/json'
   else: headers['Content-Type']='application/x-www-form-urlencoded'
  try:r=self.o.open(urllib.request.Request(URL+path,data=payload,method=method,headers=headers),timeout=15);code=r.status;data=r.read()
  except urllib.error.HTTPError as e:code=e.code;data=e.read()
  assert code==expected,(path,code,expected,data)
  return json.loads(data) if data and data.startswith((b'{',b'[')) else data
 def login(self,u,p):self.request('/login','POST',urllib.parse.urlencode(dict(username=u,password=p)).encode(),204)
a=Client();a.request('/api/devices',expected=401);ok('Accès anonyme refusé (401)')
a.request('/login','POST',b'username=admin&password=incorrect',401);ok('Mot de passe incorrect refusé (401)')
a.login('admin','NetMonitor-demo!2026');assert a.request('/api/session')['admin'];ok('Authentification administrateur')
v=Client();v.login('viewer','Viewer-demo!2026');assert not v.request('/api/session')['admin'];v.request('/api/summary');v.request('/api/collect','POST',expected=403);ok('Observateur autorisé en lecture, mutation refusée (403)')
a.request('/api/collect','POST',expected=403,csrf=False);ok('Protection CSRF')
s=a.request('/api/summary');assert s['mode']=='demo' and s['total']>=8 and s['down']>=1 and s['warning']>=1;ok('Données de démonstration, KPI et alertes')
payload={'name':'TEST-LAB','ip':'192.0.2.77','type':'Serveur','site':'LAB','enabled':True}
d=a.request('/api/devices','POST',payload,201);did=d['id'];ok('Ajout équipement (201)')
a.request('/api/devices','POST',payload,409);ok('IP dupliquée refusée (409)')
a.request('/api/devices','POST',{**payload,'ip':'999.0.2.1'},400);ok('IP invalide refusée (400)')
a.request(f'/api/devices/{did}','PUT',{**payload,'name':'TEST-MODIF'});ok('Modification équipement')
a.request('/api/collect','POST');assert a.request(f'/api/devices/{did}/metrics');ok('Collecte et historique')
a.request(f'/api/devices/{did}','DELETE',expected=204);a.request(f'/api/devices/{did}/metrics',expected=404);ok('Suppression et historique associé')
i=next(i for i in a.request('/api/incidents') if i['state']=='OPEN')
assert a.request(f"/api/incidents/{i['id']}",'PATCH',{'state':'ACK'})['state']=='ACK';ok('Prise en charge incident')
assert a.request(f"/api/incidents/{i['id']}",'PATCH',{'state':'RESOLVED'})['state']=='RESOLVED';ok('Clôture incident')
assert b'equipement' in a.request('/api/reports/incidents.csv');ok('Export CSV')
a.request('/api/collect','POST')
with sync_playwright() as p:
 browser=p.chromium.launch(executable_path=os.environ.get('CHROMIUM','/usr/bin/chromium'),headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
 page=browser.new_page(viewport={'width':1440,'height':1000},device_scale_factor=1)
 page.set_default_timeout(7000)
 errors=[];page.on('pageerror',lambda error:errors.append(str(error)))
 page.goto(URL);expect(page.get_by_role('heading',name='Connexion')).to_be_visible()
 page.screenshot(path=str(CAP/'01_connexion.png'))
 page.get_by_label("Nom d'utilisateur").fill('admin');page.get_by_label('Mot de passe').fill('NetMonitor-demo!2026');page.get_by_role('button',name='Se connecter').click()
 expect(page.get_by_role('heading',name='Vue d’ensemble')).to_be_visible();expect(page.get_by_role('button',name='RTR-ALGER-01',exact=True)).to_be_visible();page.wait_for_timeout(500)
 page.screenshot(path=str(CAP/'02_tableau_de_bord.png'),full_page=True);ok('Interface : connexion et tableau de bord')
 page.get_by_role('button',name='Équipements',exact=True).click();page.get_by_role('button',name='Ajouter',exact=True).click();expect(page.get_by_role('heading',name='Ajouter un équipement')).to_be_visible()
 page.get_by_label('Nom',exact=True).fill('SRV-LAB-02');page.get_by_label('Adresse IPv4').fill('192.0.2.88');page.get_by_label('Site',exact=True).fill('Laboratoire');page.get_by_label('Type',exact=True).select_option('Serveur')
 page.screenshot(path=str(CAP/'03_formulaire_ajout.png'));page.get_by_role('button',name='Enregistrer').click();expect(page.get_by_text('SRV-LAB-02',exact=True)).to_be_visible()
 page.screenshot(path=str(CAP/'04_equipements.png'),full_page=True);ok('Interface : ajout et inventaire')
 page.get_by_placeholder('Rechercher un équipement…').fill('SRV-LAB-02');expect(page.get_by_text('SRV-LAB-02',exact=True)).to_be_visible();assert page.locator('tbody tr').count()==1
 page.get_by_title('Modifier').click();page.get_by_label('Nom',exact=True).fill('SRV-LAB-03');page.get_by_role('button',name='Enregistrer').click();page.get_by_placeholder('Rechercher un équipement…').fill('SRV-LAB-03');expect(page.get_by_text('SRV-LAB-03',exact=True)).to_be_visible();ok('Interface : recherche et modification')
 page.on('dialog',lambda d:d.accept());page.get_by_title('Supprimer').click();expect(page.get_by_text('Aucun équipement trouvé.')).to_be_visible();ok('Interface : suppression')
 page.locator('nav button').filter(has_text='Incidents').click();expect(page.get_by_role('heading',name='Incidents',exact=True)).to_be_visible();page.screenshot(path=str(CAP/'05_incidents.png'),full_page=True)
 page.get_by_role('button',name='Rapports',exact=True).click();expect(page.get_by_role('heading',name='Rapport de supervision')).to_be_visible();page.screenshot(path=str(CAP/'06_rapport.png'),full_page=True);page.pdf(path=str(CAP/'07_rapport_demo.pdf'),format='A4',print_background=True);ok('Interface : incidents, rapport et PDF')
 assert not errors,errors;ok('Aucune exception JavaScript détectée')
 browser.close()
a.request('/logout','POST',expected=204);a.request('/api/session',expected=401);ok('Déconnexion et invalidation de session')
out='NETMONITOR PRO — TESTS EFFECTIVEMENT EXÉCUTÉS\nMode démonstration / H2 / Chromium\n\n'+'\n'.join('PASS | '+x for x in checks)+'\n\n'+str(len(checks))+' vérifications réussies.\n'
(ROOT/'docs'/'RESULTATS_TESTS.txt').write_text(out,encoding='utf-8')
print(out)
