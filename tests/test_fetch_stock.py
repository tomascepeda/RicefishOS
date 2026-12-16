import hashlib, io, tempfile, unittest, zipfile
from pathlib import Path
from tools.fetch_stock import fetch, check_url
URL="https://android.googleapis.com/packages/ota-api/package/"+"a"*40+".zip"
FP="Mobvoi/ricefish/ricefish:11/RMKB.240228.004/239:user/release-keys"
class Response(io.BytesIO):
    def geturl(self):return URL
class Opener:
    def __init__(self,data):self.data=data
    def open(self,url,timeout):return Response(self.data)
def ota(fp):
    buf=io.BytesIO()
    with zipfile.ZipFile(buf,"w") as z:
        z.writestr("META-INF/com/android/metadata",f"pre-device=ricefish\npost-build={fp}\nota-type=BLOCK\n")
    return buf.getvalue()
class FetchTest(unittest.TestCase):
    def test_fetch(self):
        source={"url":URL,"device":"ricefish","fingerprint":FP}
        raw=ota(FP);sha=hashlib.sha256(raw).hexdigest()
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);output=root/"stock.zip"
            r=fetch(source,output,sha,Opener(raw))
            self.assertEqual(output.read_bytes(),raw);self.assertTrue(r["independent_sha256_matched"])
            self.assertFalse(r["signature_verified"])
            with self.assertRaises(ValueError):fetch(source,output,sha,Opener(raw))
            for data,hashvalue in [(raw,"0"*64),(ota("other"),None)]:
                with self.assertRaises(ValueError):fetch(source,root/"bad.zip",hashvalue,Opener(data))
                self.assertFalse((root/"bad.zip").exists())
    def test_url(self):
        check_url(URL)
        for url in [URL.replace("https:","http:"),URL.replace("android.googleapis.com","android.googleapis.com.evil.test"),URL+"?x=1"]:
            with self.assertRaises(ValueError):check_url(url)
