"""Apply LumiTube's native overlays to an exact, clean Flow source checkout."""
from pathlib import Path
import re
import shutil
import sys

root = Path(sys.argv[1]).resolve()
app = root/'app'
main = app/'src/main'
res = main/'res'
kt = main/'java/io/github/aedev/flow'
def change(path, before, after):
    original = path.read_text()
    if before not in original:
        raise ValueError(f'Upstream mismatch in {path}: {before}')
    path.write_text(original.replace(before, after, 1))

gradle = app/'build.gradle.kts'
change(gradle, 'applicationId = "io.github.aedev.flow"', 'applicationId = "id.lumitube.app"')
change(gradle, 'versionCode = 20', 'versionCode = 20000')
change(gradle, 'versionName = "3.0.5"', 'versionName = "2.0.0"')
change(gradle, 'isEnable = true', 'isEnable = false')

# Keep upstream namespace and launcher alias class names for Hilt and Room.
for f in res.glob('values*/strings.xml'):
    text=f.read_text()
    text=re.sub(r'(?<![/\w])Flow(?![/\w])','LumiTube',text)
    text=re.sub(r'(<string name="app_name_uppercase"[^>]*>).*?(</string>)',r'\1LumiTube\2',text)
    if f.parent.name=='values-in':
        text=text.replace('>Periksa Pembaruan<','>Cek update<')
    f.write_text(text)
images = res/'drawable-nodpi'
images.mkdir(exist_ok=True)
for name in ['icon','logo']:
    shutil.copyfile(f'res/drawable-nodpi/{name}.png', images/f'lumi_{name}.png')
for name in ['ic_launcher','ic_launcher_round']:
    icon=res/'mipmap-anydpi-v26'/f'{name}.xml'
    src='logo' if name.endswith('round') else 'icon'
    icon.write_text(f'''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@android:color/white"/>
    <foreground android:drawable="@drawable/lumi_{src}"/>
</adaptive-icon>''')
for f in res.glob('values*/themes.xml'):
    f.write_text(f.read_text().replace('@drawable/ic_splash_logo','@drawable/lumi_logo'))
logo=kt/'ui/components/shared/FlowLogo.kt'
logo.write_text(logo.read_text().split('    Box(modifier')[0]+'''    androidx.compose.foundation.Image(
        painter = painterResource(R.drawable.lumi_logo),
        contentDescription = null,
        modifier = modifier.aspectRatio(1f),
    )
}
''')
change(kt/'ui/screens/home/FlowHeaderLogoIcon.kt','    val primaryColor = MaterialTheme.colorScheme.primary','''    if (!isDeepFlowActive) {
        io.github.aedev.flow.ui.components.shared.FlowLogo(modifier)
        return
    }
    val primaryColor = MaterialTheme.colorScheme.primary''')
pal=kt/'ui/theme/FlowPalettes.kt'
first,rest=pal.read_text().split('ThemeMode.MONOCHROME to',1)
for old,new in [('FF0000','0759D8'),('606060','006D8B'),('F3F3F3','EBF5FF'),('111111','102949'),('5F5F5F','425979'),('D7D7D7','CCDEF5'),('0759D8','75D9FF'),('AAAAAA','60DEE8'),('0F0F0F','05142B'),('1D1D1D','102642'),('343434','274767')]:
    if new=='75D9FF':
        light,dark=first.split('dark =',1)
        first=light+'dark ='+dark.replace('FF0759D8','FF75D9FF').replace('FFFFFFFF','FF062146')
    else:
        first=first.replace('0xFF'+old,'0xFF'+new)
pal.write_text(first+'ThemeMode.MONOCHROME to'+rest)
change(kt/'ui/screens/home/HomeScreen.kt','MaterialTheme.typography.titleLarge.copy(','''MaterialTheme.typography.titleLarge.copy(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
                                    ),''')
repo=kt/'data/update/UpdateRepository.kt'
repo.write_text(repo.read_text().replace('repos/Flow-Tube/Flow/','repos/vickvam/Projek-Lumi/'))
change(kt/'data/update/GitHubRelease.kt','private const val UNIVERSAL_APK = "flow.apk"','private const val UNIVERSAL_APK = "LumiTube.apk"')
vm=kt/'ui/screens/settings/home/SettingsHomeViewModel.kt'
change(vm,'private val updates: UpdateRepository,','''private val updates: UpdateRepository,
        private val lumiInstaller: io.github.aedev.flow.updater.AppUpdateInstaller,''')
change(vm,'                _updateCheck.value = result','''                if (result is UpdateCheckState.Available && result.release.apk != null) {
                    val state = lumiInstaller.state(result.release.version).first()
                    if (state is io.github.aedev.flow.data.update.UpdateDownload.Idle ||
                        state is io.github.aedev.flow.data.update.UpdateDownload.Failed
                    ) lumiInstaller.download(result.release)
                }
                _updateCheck.value = result''')
if 'import kotlinx.coroutines.flow.first\n' not in vm.read_text():
    change(vm,'import kotlinx.coroutines.flow.StateFlow','import kotlinx.coroutines.flow.first\nimport kotlinx.coroutines.flow.StateFlow')
assert 'import kotlinx.coroutines.flow.first' in vm.read_text()
for f in ('README.md','CHANGELOG.md','prepare.py'):
    shutil.copyfile(f,root/('LUMITUBE-'+f))
shutil.copyfile('LegacyImport.kt',kt/'LegacyImport.kt')
shutil.copyfile('LumiTest.kt',app/'src/test/java/io/github/aedev/flow/data/update/LumiTest.kt')
change(kt/'MainActivity.kt', '        DiscordPresenceRuntime.attachActivity(this)', '''        lifecycleScope.launch(Dispatchers.IO) { LegacyImport.runOnce(applicationContext) }
        DiscordPresenceRuntime.attachActivity(this)''')
