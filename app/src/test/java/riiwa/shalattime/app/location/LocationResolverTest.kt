package riiwa.shalattime.app.location

import org.junit.Assert.*
import org.junit.Test

/**
 * Location source priority + fresh-fix lifecycle (0.0.6).
 *
 * The 0.0.5 bug, reproduced live in Tinydroid: picking Bogor saved
 * city=Bogor in prefs, but the main screen kept showing the stored
 * GPS fix ("Current location", Surabaya times) because resolveSync
 * always preferred a stored fix over the manual city. Picking a city
 * now sets autoLocation=false, so pickSource returns MANUAL_CITY
 * even with a stored fix — and these tests pin that rule.
 */
class LocationResolverTest {

    @Test
    fun `fresh fix wins while auto is on`() {
        assertEquals(
            LocationResolver.LocationSource.GPS_FRESH,
            LocationResolver.pickSource(
                autoLocation = true, hasPermission = true,
                hasFreshFix = true, hasStoredFix = true
            )
        )
    }

    @Test
    fun `stored fix wins over manual city while auto is on`() {
        assertEquals(
            LocationResolver.LocationSource.GPS_STORED,
            LocationResolver.pickSource(
                autoLocation = true, hasPermission = true,
                hasFreshFix = false, hasStoredFix = true
            )
        )
        // No permission: a stored fix still wins (it needs no permission).
        assertEquals(
            LocationResolver.LocationSource.GPS_STORED,
            LocationResolver.pickSource(
                autoLocation = true, hasPermission = false,
                hasFreshFix = false, hasStoredFix = true
            )
        )
    }

    @Test
    fun `manual city wins once auto is off even with a stored fix`() {
        // This is the city-picker selection case: the user picked a
        // city, autoLocation went false, the stored fix must not win.
        assertEquals(
            LocationResolver.LocationSource.MANUAL_CITY,
            LocationResolver.pickSource(
                autoLocation = false, hasPermission = true,
                hasFreshFix = true, hasStoredFix = true
            )
        )
        assertEquals(
            LocationResolver.LocationSource.MANUAL_CITY,
            LocationResolver.pickSource(
                autoLocation = false, hasPermission = false,
                hasFreshFix = false, hasStoredFix = true
            )
        )
    }

    @Test
    fun `no fix anywhere falls back to the manual city`() {
        assertEquals(
            LocationResolver.LocationSource.MANUAL_CITY,
            LocationResolver.pickSource(
                autoLocation = true, hasPermission = true,
                hasFreshFix = false, hasStoredFix = false
            )
        )
    }

    @Test
    fun `fix lifecycle requesting then success or failure`() {
        val start = LocationResolver.FixState.IDLE
        val requesting = LocationResolver.fixTransition(
            start, LocationResolver.FixEvent.START
        )
        assertEquals(LocationResolver.FixState.REQUESTING, requesting)
        // A fresh request restarts at REQUESTING from any state.
        assertEquals(
            LocationResolver.FixState.REQUESTING,
            LocationResolver.fixTransition(
                LocationResolver.FixState.FAILED, LocationResolver.FixEvent.START
            )
        )
        assertEquals(
            LocationResolver.FixState.SUCCESS,
            LocationResolver.fixTransition(
                requesting, LocationResolver.FixEvent.FIX_ARRIVED
            )
        )
        assertEquals(
            LocationResolver.FixState.FAILED,
            LocationResolver.fixTransition(
                requesting, LocationResolver.FixEvent.NO_FIX
            )
        )
        assertEquals(
            LocationResolver.FixState.FAILED,
            LocationResolver.fixTransition(
                requesting, LocationResolver.FixEvent.PROVIDERS_OFF
            )
        )
        assertEquals(
            LocationResolver.FixState.FAILED,
            LocationResolver.fixTransition(
                requesting, LocationResolver.FixEvent.PERMISSION_DENIED
            )
        )
        // A stale callback outside REQUESTING changes nothing.
        assertEquals(
            LocationResolver.FixState.IDLE,
            LocationResolver.fixTransition(
                LocationResolver.FixState.IDLE, LocationResolver.FixEvent.FIX_ARRIVED
            )
        )
        assertEquals(
            LocationResolver.FixState.SUCCESS,
            LocationResolver.fixTransition(
                LocationResolver.FixState.SUCCESS, LocationResolver.FixEvent.NO_FIX
            )
        )
    }

    @Test
    fun `failure reasons map to readable codes`() {
        assertEquals("no_fix", LocationResolver.fixFailureReason(LocationResolver.FixEvent.NO_FIX))
        assertEquals("gps_disabled", LocationResolver.fixFailureReason(LocationResolver.FixEvent.PROVIDERS_OFF))
        assertEquals("permission_denied", LocationResolver.fixFailureReason(LocationResolver.FixEvent.PERMISSION_DENIED))
        assertNull(LocationResolver.fixFailureReason(LocationResolver.FixEvent.START))
        assertNull(LocationResolver.fixFailureReason(LocationResolver.FixEvent.FIX_ARRIVED))
    }
}
