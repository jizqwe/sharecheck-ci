import json
import unittest
from urllib.request import urlopen
from urllib.error import HTTPError


class SplitScenario(unittest.TestCase):
    def test_bill_for_three(self):
        with urlopen("http://127.0.0.1:8080/split/10000/3", timeout=5) as response:
            bill = json.load(response)
        self.assertEqual(bill["shares"], [3334, 3333, 3333])
        self.assertEqual(sum(bill["shares"]), 10000)
        self.assertEqual(bill["people"], 3)
        print(bill)

    def test_reject_empty_group(self):
        with self.assertRaises(HTTPError) as raised:
            urlopen("http://127.0.0.1:8080/split/10000/0", timeout=5)
        self.assertEqual(raised.exception.code, 400)


if __name__ == "__main__":
    unittest.main(verbosity=2)
