#!/usr/bin/env python3
import importlib.util
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]

def planner_module():
    spec = importlib.util.spec_from_file_location(
        "slot_planner", ROOT / "scripts" / "slot_planner.py"
    )
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class SlotPlannerTests(unittest.TestCase):
    def test_first_profile_uses_sim2_and_second_uses_sim1(self):
        planner = planner_module()
        state = planner.SlotState.empty()

        state, first = planner.enable_profile(state, "profile-a")
        state, second = planner.enable_profile(state, "profile-b")

        self.assertEqual(first, planner.Assignment("profile-a", planner.SIM_2))
        self.assertEqual(second, planner.Assignment("profile-b", planner.SIM_1))
        self.assertEqual(state.assignments, {
            "profile-a": planner.SIM_2,
            "profile-b": planner.SIM_1,
        })

    def test_third_profile_requires_explicit_replacement(self):
        planner = planner_module()
        state = planner.SlotState({
            "profile-a": planner.SIM_2,
            "profile-b": planner.SIM_1,
        })

        with self.assertRaises(planner.SlotSelectionRequired):
            planner.enable_profile(state, "profile-c")

    def test_explicit_replacement_keeps_other_profile(self):
        planner = planner_module()
        state = planner.SlotState({
            "profile-a": planner.SIM_2,
            "profile-b": planner.SIM_1,
        })

        next_state, replacement = planner.enable_profile(
            state, "profile-c", replacement_slot=planner.SIM_1
        )

        self.assertEqual(replacement, planner.Assignment("profile-c", planner.SIM_1))
        self.assertEqual(next_state.assignments, {
            "profile-a": planner.SIM_2,
            "profile-c": planner.SIM_1,
        })

    def test_disable_and_reenable_preserves_assignments(self):
        planner = planner_module()
        state = planner.SlotState({
            "profile-a": planner.SIM_2,
            "profile-b": planner.SIM_1,
        })

        disabled = planner.disable_esim(state)
        restored = planner.enable_esim(disabled)

        self.assertEqual(disabled.assignments, {})
        self.assertEqual(restored.assignments, state.assignments)

    def test_disabled_profile_is_not_restored_by_global_toggle(self):
        planner = planner_module()
        state = planner.SlotState({"profile-a": planner.SIM_1, "profile-b": planner.SIM_2})
        state, _ = planner.disable_profile(state, "profile-b")
        state = planner.enable_esim(planner.disable_esim(state))
        self.assertEqual(state.assignments, {"profile-a": planner.SIM_1})
        state, assignment = planner.enable_profile(state, "profile-c")
        self.assertEqual(assignment.slot, planner.SIM_2)

    def test_disabling_profile_frees_slot_for_next_profile(self):
        planner = planner_module()
        state = planner.SlotState({"profile-a": planner.SIM_1})

        available, removed = planner.disable_profile(state, "profile-a")
        next_state, assignment = planner.enable_profile(available, "profile-c")

        self.assertEqual(removed, planner.Assignment("profile-a", planner.SIM_1))
        self.assertEqual(assignment, planner.Assignment("profile-c", planner.SIM_2))
        self.assertEqual(next_state.assignments, {"profile-c": planner.SIM_2})


if __name__ == "__main__":
    unittest.main()

class SlotPlannerBoundaryTests(unittest.TestCase):
    def test_rejects_duplicate_slot_assignments(self):
        planner = planner_module()
        with self.assertRaises(ValueError):
            planner.SlotState({"profile-a": planner.SIM_1, "profile-b": planner.SIM_1})

    def test_rejects_invalid_replacement_slot(self):
        planner = planner_module()
        with self.assertRaises(ValueError):
            planner.enable_profile(planner.SlotState.empty(), "profile-a", replacement_slot=2)

    def test_disable_missing_profile_is_not_silent(self):
        planner = planner_module()
        with self.assertRaises(KeyError):
            planner.disable_profile(planner.SlotState.empty(), "missing")
