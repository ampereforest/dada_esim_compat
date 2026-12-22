import pathlib
import re
import unittest

PATCH = (pathlib.Path(__file__).resolve().parents[1] / 'patches/openeuicc-dada.patch').read_text()


class ChannelReconnectTest(unittest.TestCase):
    def test_reconnect_succeeds_when_stale_channel_was_already_discarded(self):
        """Zero channels before the wait must not make a valid reopened channel fail forever."""
        added = re.findall(r'^\+\s*(check\(.*numChannelsBefore.*)$', PATCH, re.M)
        self.assertEqual(added, ['check(channels.size >= numChannelsBefore) { "Less channels than before" }'])


if __name__ == '__main__':
    unittest.main()
