import gzip,struct,unittest
from tools.inspect_boot_chain import boot_metadata,avb_metadata
class BootChainTest(unittest.TestCase):
    def test_boot(self):
        kernel=gzip.compress(b"Linux version 4.19.1 test\0")
        data=bytearray(2048)+kernel
        data[:8]=b"ANDROID!"
        struct.pack_into("<I",data,8,len(kernel))
        struct.pack_into("<II",data,36,2048,1)
        result=boot_metadata(data)
        self.assertEqual(result["linux_version_candidate"],"Linux version 4.19.1 test")
        self.assertEqual(result["kernel_compression"],"gzip")
        with self.assertRaises(ValueError):boot_metadata(b"bad")
    def test_avb(self):
        data=bytearray(256);data[:4]=b"AVB0"
        struct.pack_into(">IIQQI",data,4,1,0,0,0,0)
        struct.pack_into(">QII",data,112,5,0,0)
        result=avb_metadata(data)
        self.assertEqual(result["rollback_index"],5)
        self.assertFalse(result["cryptographic_avb_validation"])
        with self.assertRaises(ValueError):avb_metadata(b"bad")
