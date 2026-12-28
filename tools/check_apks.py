"""Check the installed surface independently of a running Shizuku service."""
from pathlib import Path
import os,subprocess,zipfile
root = Path(__file__).resolve().parents[1]
sdk = Path(os.environ['ANDROID_HOME'])
aapt = sdk/'build-tools'/os.getenv('BUILD_TOOLS','36.0.0')/'aapt2'
sizes = {}
for variant in ('phone','enhanced'):
    apk=root/variant/'build/outputs/apk/debug'/f'{variant}-debug.apk'
    sizes[variant]=apk.stat().st_size
    permissions=subprocess.check_output([aapt,'dump','permissions',apk],text=True)
    assert ('moe.shizuku.manager.permission.API_V23' in permissions)==(variant=='enhanced')
    assert 'android.permission.INTERNET' in permissions
    assert 'WRITE_SECURE_SETTINGS' not in permissions and 'REQUEST_INSTALL_PACKAGES' not in permissions
    with zipfile.ZipFile(apk) as z:
        classes=b''.join(z.read(n) for n in z.namelist() if n.endswith('.dex'))
        assert (b'Lrikka/shizuku/Shizuku;' in classes)==(variant=='enhanced')
        assert (b'/system/bin/wm' in classes)==(variant=='enhanced')
        assert not any(n.startswith('lib/') or n.endswith('.apk') for n in z.namelist())
        if variant=='enhanced':
            assert 'assets/Shizuku-API-LICENSE.txt' in z.namelist()
            assert 'assets/AndroidX-Apache-2.0.txt' in z.namelist()
    print(variant, sizes[variant], 'bytes')
print('delta',sizes['enhanced']-sizes['phone'],'bytes')
