import hashlib,shutil,struct,subprocess,tempfile,unittest,zipfile
from pathlib import Path
from tools.verify_ota_signature import verify

@unittest.skipUnless(shutil.which("openssl"),"OpenSSL required")
class SignatureTest(unittest.TestCase):
    def test_valid_and_tampered(self):
        with tempfile.TemporaryDirectory() as d:
            root=Path(d);key=root/"key.pem";cert=root/"cert.pem"
            def run(*args):
                return subprocess.check_output(["openssl",*args],stderr=subprocess.DEVNULL)
            run("req","-x509","-newkey","rsa:2048","-nodes","-keyout",str(key),"-out",str(cert),
                "-subj","/CN=Ricefish synthetic test","-days","1")
            raw=root/"raw.zip"
            with zipfile.ZipFile(raw,"w") as z:z.writestr("test",b"original content")
            signed=root/"signed";signed.write_bytes(raw.read_bytes()[:-2])
            sig=root/"sig"
            run("cms","-sign","-binary","-in",str(signed),"-signer",str(cert),"-inkey",str(key),"-outform","DER","-out",str(sig))
            der=sig.read_bytes();length=len(der)+6
            ota=root/"ota.zip";ota.write_bytes(signed.read_bytes()+struct.pack("<H",length)+der+struct.pack("<HHH",length,65535,length))
            pin=hashlib.sha256(run("x509","-in",str(cert),"-outform","DER")).hexdigest()
            self.assertTrue(verify(ota,pin)["whole_file_signature_verified"])
            with self.assertRaises(ValueError):verify(ota,"0"*64)
            changed=bytearray(ota.read_bytes());changed[35]^=1;ota.write_bytes(changed)
            with self.assertRaises(ValueError):verify(ota,pin)
            with self.assertRaises(ValueError):verify(raw,pin)
