package com.example.data

import com.example.R

object TrackCatalog {
    val bundledTracks: List<Track> = listOf(
        Track(
            id = "nocturne",
            title = "Nocturne in Glass",
            artist = "Kaelen Voss",
            album = "Quiet Frequencies",
            formatBadge = "FLAC",
            sampleRateLabel = "24-bit / 192 kHz",
            durationMs = 186_000L,
            artRes = R.drawable.img_album_nocturne,
            mood = "Calm",
            baseFreqs = listOf(146.83, 220.0, 293.66, 349.23, 440.0),
            lyrics = listOf(
                LyricLine(0L, "Blue horizon settles over still water"),
                LyricLine(12_000L, "Signals fade into a silver arc of light"),
                LyricLine(24_000L, "Every echo holds its breath before the tide"),
                LyricLine(36_000L, "Glass reflections drift across the quiet frame"),
                LyricLine(48_000L, "Stay inside the space between the chords"),
                LyricLine(60_000L, "Where the noise of daylight turns to velvet"),
                LyricLine(72_000L, "Heartbeat slows beneath a midnight lens"),
                LyricLine(84_000L, "Nothing left to carry past the shoreline"),
                LyricLine(98_000L, "Soft harmonics ripple through the dark"),
                LyricLine(112_000L, "Tracing constellations on the surface"),
                LyricLine(126_000L, "Hold the note until the morning rises"),
                LyricLine(142_000L, "Stillness humming low in twenty-four bits"),
                LyricLine(160_000L, "Blue horizon opens into dawn")
            )
        ),
        Track(
            id = "solstice",
            title = "Amber Solstice",
            artist = "Mira Solis",
            album = "Eclipse Study",
            formatBadge = "ALAC",
            sampleRateLabel = "24-bit / 96 kHz",
            durationMs = 172_000L,
            artRes = R.drawable.img_album_solstice,
            mood = "Warm",
            baseFreqs = listOf(130.81, 196.0, 246.94, 329.63, 392.0),
            lyrics = listOf(
                LyricLine(0L, "Golden shadow wraps around the ring"),
                LyricLine(11_000L, "Warm tape hiss remembers every summer"),
                LyricLine(23_000L, "Slow eclipse across the quiet room"),
                LyricLine(35_000L, "Copper dust suspends inside the glow"),
                LyricLine(48_000L, "Turn the dial to meet the fading sun"),
                LyricLine(60_000L, "Let the low end breathe against the wall"),
                LyricLine(74_000L, "Seasons fold like linen in the light"),
                LyricLine(88_000L, "Every chord arrives right on time"),
                LyricLine(104_000L, "Amber embers linger on the skyline"),
                LyricLine(120_000L, "Steady pulse beneath a velvet sky"),
                LyricLine(138_000L, "Nothing rushed and nothing left behind"),
                LyricLine(154_000L, "Only warmth dissolving into dusk")
            )
        ),
        Track(
            id = "analog",
            title = "Signal Drift",
            artist = "Soraia Lab",
            album = "Harmonic Field",
            formatBadge = "WAV",
            sampleRateLabel = "32-bit / 96 kHz",
            durationMs = 164_000L,
            artRes = R.drawable.img_album_analog,
            mood = "Focus",
            baseFreqs = listOf(164.81, 246.94, 329.63, 392.0, 493.88),
            lyrics = listOf(
                LyricLine(0L, "Concentric rings expand from zero phase"),
                LyricLine(10_000L, "Precision tone locks cleanly to the grid"),
                LyricLine(22_000L, "Emerald light traces every overtone"),
                LyricLine(34_000L, "Clear alignment through the morning fog"),
                LyricLine(46_000L, "Filter sweeps open wide across the stage"),
                LyricLine(59_000L, "Sharp transient spark in stereo depth"),
                LyricLine(72_000L, "Focus settles deep inside the pocket"),
                LyricLine(86_000L, "Noise floor vanishes beneath the pulse"),
                LyricLine(100_000L, "Every cycle tuned to pure resonance"),
                LyricLine(116_000L, "Quiet clarity from end to end"),
                LyricLine(132_000L, "Steady signal drifting forward"),
                LyricLine(148_000L, "Clean decay back into silence")
            )
        ),
        Track(
            id = "velvet_horizon",
            title = "Velvet Horizon",
            artist = "Nori & Lin",
            album = "Night Transit",
            formatBadge = "FLAC",
            sampleRateLabel = "24-bit / 192 kHz",
            durationMs = 198_000L,
            artRes = R.drawable.img_album_nocturne,
            mood = "Chill",
            baseFreqs = listOf(110.0, 164.81, 220.0, 261.63, 329.63),
            lyrics = listOf(
                LyricLine(0L, "Window reflections blur the avenue"),
                LyricLine(14_000L, "Rain beads trace a rhythm on the glass"),
                LyricLine(28_000L, "Sub bass hums below the late night train"),
                LyricLine(42_000L, "City lanterns smear to painted gold"),
                LyricLine(58_000L, "Breathing steady with the passing bridges"),
                LyricLine(74_000L, "Headphones build a sanctuary here"),
                LyricLine(92_000L, "Static clears as harmony unfolds"),
                LyricLine(110_000L, "Every mile feels lighter than the last"),
                LyricLine(130_000L, "Miles away the sky begins to soften"),
                LyricLine(152_000L, "Velvet horizon pulls the night apart"),
                LyricLine(174_000L, "Quiet arrival at the final stop")
            )
        ),
        Track(
            id = "midnight_pulse",
            title = "Midnight Pulse",
            artist = "Darius K.",
            album = "Low Latency",
            formatBadge = "FLAC",
            sampleRateLabel = "24-bit / 96 kHz",
            durationMs = 158_000L,
            artRes = R.drawable.img_album_solstice,
            mood = "Energy",
            baseFreqs = listOf(196.0, 293.66, 392.0, 440.0, 587.33),
            lyrics = listOf(
                LyricLine(0L, "Spark arrives before the second bar"),
                LyricLine(11_000L, "Kick drum cuts through shadowed concrete"),
                LyricLine(24_000L, "Analog brass swells up against the roof"),
                LyricLine(36_000L, "Motion builds without a wasted frame"),
                LyricLine(50_000L, "Zero drag inside the rhythm loop"),
                LyricLine(64_000L, "Bright harmonics scatter through the room"),
                LyricLine(80_000L, "Hold the tempo steady till the drop"),
                LyricLine(96_000L, "Neon edges sharpen in the beat"),
                LyricLine(114_000L, "Echo lifts and snaps back into sync"),
                LyricLine(132_000L, "Midnight pulse runs clear until dawn")
            )
        )
    )

    val defaultNotifications: List<NotificationItem> = listOf(
        NotificationItem(
            id = "msg_maya",
            appName = "Messages",
            sender = "Maya Chen",
            preview = "Did you listen to the 24-bit master of Nocturne yet?",
            timestampLabel = "2m ago"
        ),
        NotificationItem(
            id = "msg_alex",
            appName = "Signal",
            sender = "Alex Rivera",
            preview = "Sending you my minimalist 5-column layout preset!",
            timestampLabel = "14m ago"
        ),
        NotificationItem(
            id = "msg_studio",
            appName = "Chat",
            sender = "Studio Group",
            preview = "Session starts at 8 PM — bring the lossless stems.",
            timestampLabel = "31m ago"
        )
    )

    fun findById(id: String): Track? = bundledTracks.firstOrNull { it.id == id }
}
