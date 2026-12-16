import struct,tempfile,unittest
from pathlib import Path
from tools.avb_inventory import descriptors,footer
def vb(desc):
    h=bytearray(256);h[:4]=b"AVB0"
    struct.pack_into(">QQ",h,12,0,len(desc))
    struct.pack_into(">QQ",h,96,0,len(desc))
    return bytes(h)+desc
class AvbInventoryTest(unittest.TestCase):
    def test_hash(self):
        d=bytearray(144);struct.pack_into(">QQQ",d,0,2,128,4096)
        d[24:30]=b"sha256";struct.pack_into(">IIII",d,56,6,0,0,0);d[132:138]=b"system"
        got=descriptors(vb(d))[0]
        self.assertEqual(got["partition"],"system");self.assertEqual(got["image_bytes"],4096)
        with self.assertRaises(ValueError):descriptors(vb(d)[:-1])
    def test_footer(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/"system.img";data=vb(b"")
            tail=bytearray(64);tail[:4]=b"AVBf";struct.pack_into(">IIQQQ",tail,4,1,0,4096,4096,len(data))
            p.write_bytes(b"\0"*4096+data+tail)
            self.assertEqual(footer(p)["original_bytes"],4096)
            p.write_bytes(b"\0"*64);self.assertIsNone(footer(p))
