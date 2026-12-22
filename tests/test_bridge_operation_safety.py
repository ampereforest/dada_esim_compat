import pathlib
import unittest

PATCH = (pathlib.Path(__file__).resolve().parents[1] / 'patches/openeuicc-dada.patch').read_text()
START = PATCH.index('DadaEsimBridgeService.kt b/')
BRIDGE = '\n'.join(line[1:] for line in PATCH[START:PATCH.index('\ndiff --git', START)].splitlines()
                   if line.startswith('+'))


def body(signature, end):
    start = BRIDGE.index(signature)
    return BRIDGE[start:BRIDGE.index(end, start)]


class BridgeOperationSafetyTest(unittest.TestCase):
    def test_profile_already_in_requested_state_is_not_commanded_again(self):
        code = body('fun runProfileSwitchOnPort', 'private val binder')
        self.assertLess(code.index('if (alreadyDone)'), code.index('launchProfileSwitchTask('))

    def test_profile_change_refuses_to_start_while_locked(self):
        code = body('override fun setProfileEnabledOnSlot', 'override fun renameProfile')
        self.assertLess(code.index('lockedRefusal()'), code.index('runProfileSwitchOnPort('))

    def test_later_route_step_waits_for_unlock_before_giving_up(self):
        code = body('suspend fun performRouteSwitch', 'RouteChoiceSafety.allowed')
        self.assertLess(code.index('withTimeoutOrNull(UNLOCK_WAIT_MILLIS)'), code.index('lockedRefusal()'))

    def test_every_sim_change_holds_the_lock_screen_guard(self):
        helper = body('fun <T> changingSims', 'private inline fun')
        self.assertIn('SimSwitchLockGuard.hold(', helper)
        for operation, end in (('override fun setProfileEnabledOnSlot', 'override fun renameProfile'),
                               ('override fun switchSlot2Route', '\n        }')):
            self.assertIn('changingSims', body(operation, end))


if __name__ == '__main__':
    unittest.main()
