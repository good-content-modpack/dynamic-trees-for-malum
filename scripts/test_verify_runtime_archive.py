from io import BytesIO
import json
import unittest
from zipfile import ZipFile

import verify_runtime_archive as archive


class RuntimeArchiveTest(unittest.TestCase):
    def test_only_exact_shipping_wiring_passes(self):
        with self.fixture() as candidate:
            archive.verify(candidate)
        for bad in ('manifest','mixins','class','game_test','refmap'):
            with self.subTest(bad=bad), self.fixture(bad) as candidate:
                with self.assertRaises(ValueError):
                    archive.verify(candidate)

    @staticmethod
    def fixture(bad=None):
        jar_bytes = BytesIO()
        package = archive.PACKAGE.replace('.','/')
        mapping = {package+'/WeepingWellStructureMixin': {'findGenerationPoint':
            'Lcom/sammy/malum/common/worldgen/WeepingWellStructure;m_214086_()Ljava/util/Optional;'}}
        with ZipFile(jar_bytes,'w') as jar:
            registration = 'MixinConfigs: dtmalum.\r\n mixins.json\r\n'
            if bad == 'manifest':
                registration = '\r\nName: not_main\r\n'+registration
            jar.writestr('META-INF/MANIFEST.MF','Manifest-Version: 1.0\r\n'+registration+'\r\n')
            names = list(archive.REQUIRED)
            if bad == 'mixins':
                names.remove('DynamicTreeFeatureMixin')
            jar.writestr(archive.CONFIG,json.dumps({'required':True,'package':archive.PACKAGE,'refmap':archive.REFMAP,'mixins':names}))
            for name in archive.REQUIRED:
                if bad != 'class' or name != 'WeepingWellStructureMixin':
                    jar.writestr(package+'/'+name+'.class',b'only entry witnessing is under test')
            jar.writestr(archive.REFMAP,json.dumps({'mappings':mapping, 'data':{'searge':{} if bad == 'refmap' else mapping}}))
            if bad == 'game_test':
                jar.writestr('com/goodcontent/dtmalum/gametest/Leak.class', b'not shipping')
        return jar_bytes


if __name__ == '__main__':
    unittest.main()
