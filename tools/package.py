"""Package only the two-sided Skill. No host, test code, secrets or APKs."""
from pathlib import Path
from tempfile import TemporaryDirectory
import subprocess, shutil, sys

base = Path(__file__).resolve().parents[1]
for name in ('reach', 'reach_shizuku'):
    skill = Path('application/skills') / name
    target = base / 'dist' / (name + '.patch.txt')
    with TemporaryDirectory() as root:
        shutil.copytree(base / skill, Path(root) / skill)
        def git(*args):
            return subprocess.check_output(['git', *args], cwd=root)
        git('init', '-q')
        git('add', str(skill))
        patch = git('diff', '--cached', '--no-ext-diff', '--no-color', '--abbrev=12')
    if '--check' in sys.argv:
        if target.read_bytes() != patch:
            raise SystemExit('Rebuild the patch')
    else:
        target.parent.mkdir(exist_ok=True)
        target.write_bytes(patch)
