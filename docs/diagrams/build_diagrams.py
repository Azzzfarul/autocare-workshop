from PIL import Image, ImageDraw, ImageFont
from pathlib import Path
import math, textwrap, xml.etree.ElementTree as E

OUT=Path(__file__).parent
FONT='/System/Library/Fonts/Supplemental/Arial.ttf'
BOLD='/System/Library/Fonts/Supplemental/Arial Bold.ttf'
INK='#243447'; BLUE='#deebf7'; GREEN='#e4f0e4'; YELLOW='#fff2cc'; GREY='#eef0f3'

class Diagram:
    def __init__(self,name,title,subtitle,h=1050):
        self.name=name;self.w=1200;self.h=h;self.nodes=[];self.edges=[]
        self.text('title',title,30,16,1140,42,30,True)
        self.text('subtitle',subtitle,30,64,1140,58,21)
    def node(self,id,text,x,y,w,h,kind='box',fill=BLUE,size=23,bold=False):
        self.nodes.append(dict(id=id,text=text,x=x,y=y,w=w,h=h,kind=kind,fill=fill,size=size,bold=bold));return id
    def text(self,id,t,x,y,w,h,size=22,bold=False):return self.node(id,t,x,y,w,h,'text','white',size,bold)
    def boundary(self,id,t,x,y,w,h):return self.node(id,t,x,y,w,h,'boundary','white',23,True)
    def edge(self,id,source,target,pts,label='',dashed=False,arrow=True,labelpos=None):
        self.edges.append(dict(id=id,source=source,target=target,pts=pts,label=label,dashed=dashed,arrow=arrow,labelpos=labelpos))
    def save(self):
        scale=2;im=Image.new('RGB',(self.w*scale,self.h*scale),'white');d=ImageDraw.Draw(im)
        def font(size,bold=False):return ImageFont.truetype(BOLD if bold else FONT,size*scale)
        def coords(box):return tuple(round(v*scale) for v in box)
        def multiline(t,x,y,w,h,size,bold=False,center=True):
            f=font(size,bold);lines=[]
            for para in t.split('\n'):
                words=para.split();line=''
                for word in words:
                    trial=(line+' '+word).strip()
                    if d.textlength(trial,font=f)>w*scale-14*scale and line:lines.append(line);line=word
                    else:line=trial
                lines.append(line)
            lh=int(size*1.24*scale);height=len(lines)*lh
            if height>h*scale:raise ValueError((self.name,t,lines,height,h*scale))
            yy=y*scale+(h*scale-height)/2 if center else (y+8)*scale
            for line in lines:
                xx=x*scale+(w*scale-d.textlength(line,font=f))/2 if center else (x+10)*scale
                d.text((xx,yy),line,font=f,fill=INK);yy+=lh
        def dashedline(a,b,color=INK,width=2):
            dx=b[0]-a[0];dy=b[1]-a[1];dist=math.hypot(dx,dy)
            for q in range(0,int(dist),12):
                e=min(q+7,dist)
                d.line(coords((a[0]+dx*q/dist,a[1]+dy*q/dist,a[0]+dx*e/dist,a[1]+dy*e/dist)),fill=color,width=width*scale)
        for n in self.nodes:
            x,y,w,h=n['x'],n['y'],n['w'],n['h'];box=coords((x,y,x+w,y+h));kind=n['kind']
            if kind=='boundary':
                d.rectangle(box,outline='#8c98a5',width=2*scale)
                multiline(n['text'],x+10,y+3,w-20,40,n['size'],True)
            elif kind=='actor':
                cx=(x+w/2)*scale;cy=(y+25)*scale;r=13*scale
                d.ellipse((cx-r,cy-r,cx+r,cy+r),outline=INK,width=2*scale)
                d.line((cx,cy+r,cx,cy+65*scale),fill=INK,width=2*scale)
                d.line((cx-30*scale,cy+34*scale,cx+30*scale,cy+34*scale),fill=INK,width=2*scale)
                d.line((cx,cy+65*scale,cx-25*scale,cy+95*scale),fill=INK,width=2*scale)
                d.line((cx,cy+65*scale,cx+25*scale,cy+95*scale),fill=INK,width=2*scale)
                multiline(n['text'],x,y+125,w,h-125,n['size'],False)
            elif kind=='text':multiline(n['text'],x,y,w,h,n['size'],n['bold'],False)
            else:
                if kind=='ellipse':d.ellipse(box,fill=n['fill'],outline=INK,width=2*scale)
                else:d.rounded_rectangle(box,radius=10*scale if kind=='state' else 0,fill=n['fill'],outline=INK,width=2*scale)
                multiline(n['text'],x,y,w,h,n['size'],n['bold'])
        for e in self.edges:
            pts=e['pts']
            for a,b in zip(pts,pts[1:]):
                if e['dashed']:dashedline(a,b)
                else:d.line(coords((*a,*b)),fill=INK,width=2*scale)
            if e['arrow']:
                a,b=pts[-2:];ang=math.atan2(b[1]-a[1],b[0]-a[0]);l=12
                p1=(b[0]-l*math.cos(ang-.45),b[1]-l*math.sin(ang-.45));p2=(b[0]-l*math.cos(ang+.45),b[1]-l*math.sin(ang+.45))
                d.polygon([coords(b),coords(p1),coords(p2)],fill=INK)
            if e['label']:
                x,y,w,h=e['labelpos'];d.rectangle(coords((x,y,x+w,y+h)),fill='white');multiline(e['label'],x,y,w,h,20)
        im.save(OUT/(self.name+'.png'))
        return self.xml()
    def xml(self):
        diagram=E.Element('diagram',id=self.name,name=self.name)
        model=E.SubElement(diagram,'mxGraphModel',grid='1',gridSize='10',page='0',pageWidth=str(self.w),pageHeight=str(self.h),background='#ffffff')
        root=E.SubElement(model,'root');E.SubElement(root,'mxCell',id='0');E.SubElement(root,'mxCell',id='1',parent='0')
        for n in self.nodes:
            kind=n['kind'];style=f"html=0;whiteSpace=wrap;fontFamily=Arial;fontSize={n['size']};fontColor={INK};fontStyle={1 if n['bold'] else 0};fillColor={n['fill']};strokeColor={INK};spacing=8;"
            if kind=='text':style+='shape=text;strokeColor=none;align=left;'
            elif kind=='boundary':style+='verticalAlign=top;strokeColor=#8c98a5;fillColor=none;'
            elif kind=='ellipse':style+='ellipse;'
            elif kind=='actor':style+='shape=umlActor;verticalLabelPosition=bottom;verticalAlign=top;'
            elif kind=='state':style+='rounded=1;arcSize=12;'
            c=E.SubElement(root,'mxCell',id=n['id'],value=n['text'],style=style,vertex='1',parent='1')
            E.SubElement(c,'mxGeometry',x=str(n['x']),y=str(n['y']),width=str(n['w']),height=str(n['h'] if kind!='actor' else 110),**{'as':'geometry'})
        for e in self.edges:
            style=f"edgeStyle=none;html=0;fontFamily=Arial;fontSize=20;labelBackgroundColor=#ffffff;endArrow={'block' if e['arrow'] else 'none'};endFill=1;dashed={1 if e['dashed'] else 0};"
            byid={n['id']:n for n in self.nodes}
            for prefix,id,point in [('exit',e['source'],e['pts'][0]),('entry',e['target'],e['pts'][-1])]:
                node=byid[id];nh=110 if node['kind']=='actor' else node['h']
                style+=f"{prefix}X={(point[0]-node['x'])/node['w']};{prefix}Y={(point[1]-node['y'])/nh};{prefix}Perimeter=0;"
            if e['labelpos']:style+=f"labelWidth={e['labelpos'][2]};whiteSpace=wrap;"
            c=E.SubElement(root,'mxCell',id=e['id'],value=e['label'],style=style,edge='1',parent='1',source=e['source'],target=e['target'])
            g=E.SubElement(c,'mxGeometry',relative='1',**{'as':'geometry'})
            if e['labelpos']:
                pts=e['pts'];lengths=[math.dist(a,b) for a,b in zip(pts,pts[1:])];remaining=sum(lengths)/2
                for a,b,length in zip(pts,pts[1:],lengths):
                    if remaining<=length:
                        mid=(a[0]+(b[0]-a[0])*remaining/length,a[1]+(b[1]-a[1])*remaining/length);break
                    remaining-=length
                x,y,w,h=e['labelpos'];E.SubElement(g,'mxPoint',x=str(x+w/2-mid[0]),y=str(y+h/2-mid[1]),**{'as':'offset'})
            if len(e['pts'])>2:
                arr=E.SubElement(g,'Array',**{'as':'points'})
                for x,y in e['pts'][1:-1]:E.SubElement(arr,'mxPoint',x=str(x),y=str(y))
        return diagram

diagrams=[]
d=Diagram('Module 3 - Use Case Diagram','Module 3 use case diagram','Work Order and Mechanic Workflow | Dong Mingkang | Integrated module-3-workflow branch',1080)
d.boundary('system','AutoCare Workshop — Module 3',260,140,680,780)
d.node('advisor','Service Advisor',30,240,190,195,'actor',size=23)
d.node('mechanic','Assigned Mechanic',30,625,190,195,'actor',size=23)
d.node('customer','Vehicle Owner',980,240,190,195,'actor',size=23)
d.node('inspector','Independent Inspector',980,625,190,195,'actor',size=23)
for id,t,y in [('uc1','UC3.1\nDiagnose and obtain\nquotation approval',210),('uc2','UC3.2\nAutomatically allocate\na suitable mechanic',380),('uc3','UC3.3\nRecord mechanic\nworking time',550),('uc4','UC3.4\nPerform independent\nquality control',720)]:d.node(id,t,395,y,410,140,'ellipse')
d.edge('a1','advisor','uc1',[(170,290),(395,280)],arrow=False)
d.edge('a2','advisor','uc2',[(170,335),(395,450)],arrow=False)
d.edge('c1','customer','uc1',[(1030,300),(805,280)],arrow=False)
d.edge('m1','mechanic','uc3',[(170,690),(395,620)],arrow=False)
d.edge('m2','mechanic','uc4',[(170,740),(395,790)],arrow=False)
d.edge('i1','inspector','uc4',[(1030,720),(805,790)],arrow=False)
d.text('note','The owner approves or rejects UC3.1. The assigned mechanic submits work in UC3.4; a different active mechanic with inspection permission records the result.',50,945,1100,88,23)
diagrams.append(d)

d=Diagram('Module 3 - Component Diagram (Spring Boot)','Module 3 Spring Boot component diagram','Integrated branch | Shared Module 1 email accounts and CSRF protection',1210)
d.boundary('app','Spring Boot application',35,135,1130,1000)
d.node('security','«security» SecurityConfig\nWorkOrderApiSecurity\nEmail login and CSRF',60,200,300,135,fill=GREY)
d.node('page','«controller»\nWorkOrderPageController\n/work-orders + /my/work-orders',420,200,335,135)
d.node('api','«REST controller»\nWorkflowController\n/api/work-orders/{id}/…',800,200,330,135)
d.node('base','«service»\nWorkOrderService\nCRUD, items, status',75,440,310,130)
d.node('svc','«services» WorkflowService\n+ WorkflowActors\nTransactions and actor mapping',535,440,475,130)
d.node('core','«reusable component»\nautocare.workflow.Workflow\nState and business guards',60,700,400,135,fill=GREEN)
d.node('repos','«repositories»\nWorkOrderRepository\nMechanicRepository',545,700,465,135)
d.node('data','«entities» WorkOrder / Mechanic\nWorkflow JSON + version\nMechanicIdentity duty mapping',350,940,680,140,fill=GREY)
d.edge('sp','security','page',[(360,265),(420,265)])
d.edge('pbase','page','base',[(490,335),(490,390),(230,390),(230,440)])
d.edge('ps','page','svc',[(650,335),(650,440)])
d.edge('as','api','svc',[(960,335),(960,390),(850,390),(850,440)])
d.edge('sc','svc','core',[(535,510),(470,510),(470,650),(270,650),(270,700)],label='invoke rules',labelpos=(305,612,160,32))
d.edge('sr','svc','repos',[(775,570),(775,700)],label='lock and query',labelpos=(795,610,185,34))
d.edge('bc','base','core',[(175,570),(175,700)])
d.edge('br','base','repos',[(385,540),(500,540),(500,675),(625,675),(625,700)])
d.edge('rd','repos','data',[(775,835),(775,940)],label='load / persist',labelpos=(800,870,170,36))
d.text('scope','The same shared/workflow-core source is compiled by Spring and OSGi. Module 2 creates RECEIVED orders; Modules 1, 4 and 5 retain their existing order lookups and billing interfaces.',45,1140,1110,65,20)
diagrams.append(d)

d=Diagram('Module 3 - Component Diagram (OSGi)','Module 3 OSGi component diagram','Integrated branch | Declarative Services and Felix Gogo | bnd 7.1.0',1160)
d.boundary('felix','Apache Felix framework and Declarative Services runtime',35,140,1130,860)
d.node('module1','«bundle» autocare-customer\nAccountService + CustomerService\nOptional WorkOrderLookup client',65,210,450,135,fill=GREY,size=22)
d.node('module2','«bundle» autocare-appointment\nOptional dynamic WorkOrderCreation\nConvert appointment to a real order',680,210,450,135,fill=GREY,size=22)
d.boundary('bundle','«bundle» autocare-workorder',65,440,1065,500)
d.node('service','«DS component» WorkOrderServiceImpl\nProvides WorkOrderService\nand WorkOrderLookup\nIn-memory work-order state',90,515,450,180,size=22)
d.node('commands','«DS component» WorkOrderCommands\nworkorder:* Gogo commands\nModule 1 login and duty checks',680,515,400,180,size=22)
d.node('core','«shared business component»\nautocare.workflow.Workflow\nNo framework dependencies',90,770,450,125,fill=GREEN,size=22)
d.node('bridge','«DS component»\nAppointmentWorkOrderBridge\nProvides WorkOrderCreation',680,770,400,125,size=22)
d.edge('usesM1','service','module1',[(210,515),(210,345)],label='@Reference',labelpos=(75,365,160,38))
d.edge('lookup','module1','service',[(430,345),(430,515)],label='lookup callback',dashed=True,labelpos=(310,365,210,38))
d.edge('commandsService','commands','service',[(680,595),(540,595)],label='@Reference',labelpos=(545,550,130,35))
d.edge('rules','service','core',[(310,695),(310,770)])
d.edge('bridgeService','bridge','service',[(680,830),(605,830),(605,655),(540,655)])
d.edge('convert','module2','bridge',[(930,345),(1150,345),(1150,735),(880,735),(880,770)],label='dynamic callback',dashed=True,labelpos=(800,365,260,38))
d.text('lifecycle','SCR registers services and injects references. Stopping Module 3 removes its commands and clears the optional Module 1 and 2 callbacks. Restarting rebinds them and creates fresh in-memory order state.',45,1020,1110,105,22)
diagrams.append(d)

d=Diagram('Module 3 - Work Order State Flow','Module 3 work order state flow','Implemented business rules | Guards appear beside transitions',1170)
d.node('received','RECEIVED',80,175,360,90,'state',GREY,26,True)
d.node('await','AWAITING_APPROVAL',80,385,360,100,'state',BLUE,25,True)
d.node('progress','IN_PROGRESS',80,680,360,100,'state',BLUE,26,True)
d.node('qc','QUALITY_CHECK',710,680,365,100,'state',YELLOW,26,True)
d.node('done','COMPLETED\nTerminal',710,935,365,100,'state',GREEN,25,True)
d.node('cancel','CANCELLED\nTerminal',80,935,360,100,'state',GREY,25,True)
d.edge('quote','received','await',[(260,265),(260,385)],label='Diagnosis + positive estimate\nAt least one service item',labelpos=(80,285,360,74))
d.edge('start','await','progress',[(260,485),(260,680)],label='Current quote approved by owner\nSuitable mechanic assigned\nAdvisor starts repair',labelpos=(40,535,440,102))
d.edge('revision','await','await',[(440,410),(550,410),(550,335),(330,335),(330,385)],label='Revise quote:\nclear old decision',labelpos=(450,273,250,60))
d.text('reject','Owner rejects: remain AWAITING_APPROVAL.\nA revised quote requires a new decision.',690,375,440,100,23)
d.edge('submit','progress','qc',[(440,730),(710,730)],label='Submit for QC\nServices + recorded time\nNo active clock',labelpos=(455,780,250,90))
d.edge('fail','qc','progress',[(900,680),(900,590),(580,590),(580,700),(440,700)],label='Independent inspector FAIL\nNotes required; rework',labelpos=(620,505,480,65))
d.edge('pass','qc','done',[(895,780),(895,935)],label='Independent inspector PASS\nNotes + completion timestamp',labelpos=(730,825,410,70))
d.edge('cancelrule','progress','cancel',[(260,780),(260,935)],label='Any non-terminal state:\ncancel only if clock stopped',dashed=True,labelpos=(35,815,400,74))
d.text('guards','During IN_PROGRESS only the assigned mechanic can clock in or out. An active clock blocks QC and cancellation. Inspection requires a different active mechanic with inspection permission. Terminal states reject further changes.',50,1055,1100,100,23)
diagrams.append(d)

allroot=E.Element('mxfile',host='app.diagrams.net',agent='AutoCare Module 3 diagrams')
for d in diagrams:
    page=d.save();allroot.append(page)
    single=E.Element('mxfile',host='app.diagrams.net');single.append(d.xml())
    E.ElementTree(single).write(OUT/(d.name+'.drawio'),encoding='utf-8',xml_declaration=True)
E.ElementTree(allroot).write(OUT/'Module 3 - All Diagrams.drawio',encoding='utf-8',xml_declaration=True)
print('Created four PNG diagrams, four editable drawio files and one combined drawio file.')
