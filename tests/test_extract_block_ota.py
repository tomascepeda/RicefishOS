import hashlib, io, tempfile, unittest, zipfile
from pathlib import Path
from tools.extract_block_ota import reconstruct, parse_transfer, extract, BLOCK

class ExtractTest(unittest.TestCase):
    def test_reconstruct(self):
        dst=io.BytesIO()
        # Bytes are provided in transfer order, not sorted block order.
        reconstruct("4\n3\n0\n0\nnew 2,2,3\nzero 2,1,2\nnew 2,0,1\n",io.BytesIO(b"A"*BLOCK+b"B"*BLOCK),dst)
        self.assertEqual(dst.getvalue(),b"B"*BLOCK+b"\0"*BLOCK+b"A"*BLOCK)
    def test_invalid_lists(self):
        for value in ["4\n1\n0\n0\nmove 2,0,1\n","4\n2\n0\n0\nnew 2,0,1\n",
                      "4\n1\n0\n0\nnew 2,0,1\nzero 2,0,1\n","4\n1\n0\n0\nerase 2,0,1\n",
                      "4\n1\n0\n1\nnew 2,0,1\n","1\n1\nnew 2,0,2\n"]:
            with self.assertRaises(ValueError):parse_transfer(value)
    def test_truncated_and_trailing(self):
        for data in (b"x",b"x"*(BLOCK+1)):
            with self.assertRaises(ValueError):reconstruct("1\n1\nnew 2,0,1\n",io.BytesIO(data),io.BytesIO())
    def test_extract(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);ota=root/"stock.zip";fp="Mobvoi/ricefish/ricefish:11/test/1:user/release-keys"
            with zipfile.ZipFile(ota,"w") as z:
                z.writestr("META-INF/com/android/metadata",f"pre-device=ricefish\npost-build={fp}\nota-type=BLOCK\n")
                z.writestr("system.transfer.list","4\n1\n0\n0\nnew 2,0,1\n")
                z.writestr("system.new.dat",b"S"*BLOCK)
            sha=hashlib.sha256(ota.read_bytes()).hexdigest()
            report={"ro.product.device":"ricefish","ro.build.fingerprint":fp}
            output=root/"out"
            manifest=extract(ota,sha,report,output)
            self.assertFalse(manifest["flashable"])
            self.assertEqual((output/"system.img").read_bytes(),b"S"*BLOCK)
            self.assertEqual(manifest["images"][0]["sha256"],hashlib.sha256(b"S"*BLOCK).hexdigest())
            with self.assertRaises(ValueError):extract(ota,sha,report,output)
            with self.assertRaises(ValueError):extract(ota,"0"*64,report,root/"bad")
            self.assertFalse((root/"bad").exists())
    def test_brotli(self):
        try:import brotli
        except ImportError:self.skipTest("optional Brotli dependency")
        from tools.extract_block_ota import decode_brotli
        target=io.BytesIO()
        decode_brotli(io.BytesIO(brotli.compress(b"a"*BLOCK)),target,BLOCK)
        self.assertEqual(target.read(),b"a"*BLOCK)
        with self.assertRaises(ValueError):decode_brotli(io.BytesIO(brotli.compress(b"a"*(BLOCK+1))),io.BytesIO(),BLOCK)
