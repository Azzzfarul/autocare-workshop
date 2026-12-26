"""Exercise the packaged Felix/Gogo application and dynamic Module 3 rebinding; Unix PTY, stdlib only."""
from pathlib import Path
import datetime, os, pty, re, select, subprocess, time
ROOT=Path(__file__).resolve().parents[1]
java=str(Path(os.environ['JAVA_HOME'])/'bin/java') if 'JAVA_HOME' in os.environ else 'java'
master,slave=pty.openpty();p=subprocess.Popen([java,'-jar',str(ROOT/'osgi-app/autocare-app/target/autocare.jar')],stdin=slave,stdout=slave,stderr=slave,cwd=ROOT,start_new_session=True);os.close(slave)
transcript=[]
def read_prompt(timeout=25):
    out='';deadline=time.monotonic()+timeout
    while time.monotonic()<deadline:
        if select.select([master],[],[],.1)[0]:
            try:chunk=os.read(master,65536).decode(errors='replace')
            except OSError:raise AssertionError('Felix exited: '+out)
            out+=chunk
            if 'g! ' in out:transcript.append(out);return out
        if p.poll() is not None:raise AssertionError('Felix exited: '+out)
    raise AssertionError('Timed out waiting for Gogo: '+out)
def run(command,expected=None):
    os.write(master,(command+'\n').encode());out=read_prompt()
    if expected is not None:assert expected in out,(command,out,expected)
    return out
try:
    read_prompt()
    deadline=time.monotonic()+20
    while True:
        out=run('workorder:login advisor@example.com advisor123')
        if 'Work order session:' in out:break
        assert 'CommandNotFoundException' in out and time.monotonic()<deadline,out
        time.sleep(.2)
    run('workorder:create VKA8821 "Oil service"','WO #1001')
    run('workorder:quote 1001 "Oil inspection" 150.00 GENERAL','AWAITING_APPROVAL')
    run('workorder:approve 1001','Refused:')
    run('workorder:login ahmad@example.com customer123','Work order session:')
    run('workorder:approve 1001','approval=true')
    run('workorder:login advisor@example.com advisor123','Work order session:')
    run('workorder:assign 1001','mechanic=1');run('workorder:start 1001','IN_PROGRESS')
    run('workorder:login tech1@example.com mechanic123','Work order session:')
    run('workorder:clockin 1001','IN_PROGRESS');run('workorder:clockin 1001','Refused:')
    run('workorder:submit 1001','Refused:');run('workorder:clockout 1001','IN_PROGRESS');run('workorder:submit 1001','QUALITY_CHECK')
    run('workorder:login tech2@example.com mechanic123','Work order session:')
    run('workorder:fail 1001 "Rework required"','IN_PROGRESS')
    run('workorder:login tech1@example.com mechanic123','Work order session:');run('workorder:submit 1001','QUALITY_CHECK')
    run('workorder:login tech2@example.com mechanic123','Work order session:');run('workorder:pass 1001 "Road test passed"','COMPLETED')
    run('workorder:cancel 1001','Refused:')
    run('customer:login advisor@example.com advisor123')
    run('customer:show VKA8821','WO-1001')
    date=(datetime.date.today()+datetime.timedelta(days=4)).isoformat()
    out=run(f'appointment:book VKA8821 "Oil service" 1 "Hafiz Rahman" {date} 09:00','Booked appointment #')
    appt=int(re.search(r'Booked appointment #(\d+)',out).group(1))
    out=run('lb -s');bundle=int(re.search(r'(?m)^\s*(\d+)\|[^\n]*autocare-workorder',out).group(1))
    run(f'stop {bundle}')
    run(f'appointment:convert {appt}','unavailable')
    run(f'start {bundle}')
    run(f'appointment:convert {appt}','-> WO #1001')
    run('workorder:login advisor@example.com advisor123','Work order session:');run('workorder:show 1001','RECEIVED')
    print('PASS: packaged Felix/Gogo lifecycle, role/clock/QC guards, Module 1 accounts, Module 2 callback and stop/start rebinding')
finally:
    (ROOT/'verification/module3-osgi-runtime.log').write_text(''.join(transcript))
    p.terminate()
    try:p.wait(timeout=15)
    except subprocess.TimeoutExpired:p.kill();p.wait()
    os.close(master)
