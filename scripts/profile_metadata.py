"""Pure metadata merge rules shared by the Android profile cache boundary."""

UNKNOWN = "Unknown"


def merge_metadata(saved, fresh):
    """Keep the last known value when a disabled profile cannot be queried."""
    return {
        key: fresh.get(key) or saved.get(key) or UNKNOWN
        for key in ("phone_number", "network_types")
    }
