import io,unittest
from tools.reconstruct_lab import reconstruct,parse_lab,BLOCK
class LabTest(unittest.TestCase):
    def test_erase_and_write_count(self):
        out=io.BytesIO()
        reconstruct("4\n2\n0\n0\nerase 2,0,2\nnew 2,2,3\nzero 2,4,5\n",io.BytesIO(b"A"*BLOCK),out)
        self.assertEqual(out.getvalue(),b"\0"*(2*BLOCK)+b"A"*BLOCK+b"\0"*(2*BLOCK))
    def test_invalid(self):
        for s in ["4\n3\n0\n0\nnew 2,2,3\n","4\n1\n0\n0\nerase 2,0,2\nnew 2,1,2\n","4\n1\n0\n0\nmove 2,0,1\n"]:
            with self.assertRaises(ValueError):parse_lab(s)
