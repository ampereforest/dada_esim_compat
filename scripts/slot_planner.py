"""Deterministic dual-eSIM slot assignment policy.

The planner is deliberately hardware-agnostic. It only decides logical ownership;
route changes and profile operations remain in the privileged bridge.
"""
from dataclasses import dataclass
from typing import Dict, Optional, Tuple

SIM_1 = 0
SIM_2 = 1
_VALID_SLOTS = frozenset((SIM_1, SIM_2))


class SlotSelectionRequired(Exception):
    """Raised when both logical slots are occupied and no replacement was chosen."""


@dataclass(frozen=True)
class Assignment:
    profile_id: str
    slot: int

    def __post_init__(self):
        if not self.profile_id:
            raise ValueError("profile_id is required")
        if self.slot not in _VALID_SLOTS:
            raise ValueError("slot must be SIM_1 or SIM_2")


@dataclass(frozen=True)
class SlotState:
    assignments: Dict[str, int]
    remembered_assignments: Dict[str, int]

    def __init__(self, assignments=None, remembered_assignments=None):
        active = dict(assignments or {})
        remembered = dict(active if remembered_assignments is None else remembered_assignments)
        _validate_assignments(active)
        _validate_assignments(remembered)
        object.__setattr__(self, "assignments", active)
        object.__setattr__(self, "remembered_assignments", remembered)

    @classmethod
    def empty(cls):
        return cls()


def _validate_assignments(assignments: Dict[str, int]) -> None:
    if len(assignments) != len(set(assignments.values())):
        raise ValueError("a logical slot cannot have multiple active profiles")
    for profile_id, slot in assignments.items():
        Assignment(profile_id, slot)


def _replace(assignments: Dict[str, int], profile_id: str, slot: int) -> Dict[str, int]:
    updated = {key: value for key, value in assignments.items() if value != slot}
    updated[profile_id] = slot
    return updated


def enable_profile(
    state: SlotState,
    profile_id: str,
    replacement_slot: Optional[int] = None,
) -> Tuple[SlotState, Assignment]:
    """Enable a profile using the first free slot, or an explicit replacement slot."""
    if profile_id in state.assignments:
        slot = state.assignments[profile_id]
        return state, Assignment(profile_id, slot)
    if replacement_slot is not None and replacement_slot not in _VALID_SLOTS:
        raise ValueError("replacement_slot must be SIM_1 or SIM_2")

    occupied = set(state.assignments.values())
    if replacement_slot is None:
        if SIM_2 not in occupied:
            slot = SIM_2
        elif SIM_1 not in occupied:
            slot = SIM_1
        else:
            raise SlotSelectionRequired(profile_id)
    else:
        slot = replacement_slot

    assignments = _replace(state.assignments, profile_id, slot)
    remembered = _replace(state.remembered_assignments, profile_id, slot)
    return SlotState(assignments, remembered), Assignment(profile_id, slot)


def disable_profile(state: SlotState, profile_id: str) -> Tuple[SlotState, Assignment]:
    """Disable one active profile and remove it from the global restore plan."""
    if profile_id not in state.assignments:
        raise KeyError(profile_id)
    assignment = Assignment(profile_id, state.assignments[profile_id])
    active = dict(state.assignments)
    del active[profile_id]
    remembered = dict(state.remembered_assignments)
    remembered.pop(profile_id, None)
    return SlotState(active, remembered), assignment


def disable_esim(state: SlotState) -> SlotState:
    """Hide active eSIM assignments while retaining the persisted slot plan."""
    return SlotState({}, state.assignments if state.assignments else state.remembered_assignments)


def enable_esim(state: SlotState) -> SlotState:
    """Restore persisted assignments after a global eSIM OFF → ON transition."""
    return SlotState(state.remembered_assignments, state.remembered_assignments)
