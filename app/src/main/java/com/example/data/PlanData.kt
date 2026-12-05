package com.example.data

object PlanData {
    const val SOCIAL_DRAFT =
        "OFF TASK PODCAST: New episode out now. Three hosts. Three perspectives. Listen through the link in bio. #OffTaskPodcast"

    val HOSTS: List<String> = listOf(
        "Kody Loper",
        "Kiersten Sullivan",
        "Breonna Norsworthy",
    )

    val INITIAL_PLAN: List<Phase> = listOf(
        Phase(
            id = "foundation",
            title = "Phase 1: Foundation",
            description = "Setting the sociological and psychological groundwork for Off Task.",
            tasks = listOf(
                RoadmapTask(
                    id = "f1",
                    text = "Define the \"Why\"",
                    description = "Establish the core sociology/psychology focus. What specific human behaviors will you dissect?",
                    completed = false,
                ),
                RoadmapTask(
                    id = "f2",
                    text = "Setup Distribution",
                    description = "Create a free account on Spotify for Podcasters.",
                    completed = false,
                    resourceName = "Spotify for Podcasters",
                    resourceUrl = "https://podcasters.spotify.com/",
                ),
                RoadmapTask(
                    id = "f3",
                    text = "Brand Identity",
                    description = "Design a simple logo and cover art using Canva.",
                    completed = false,
                    resourceName = "Canva (Free)",
                    resourceUrl = "https://www.canva.com/",
                ),
            ),
        ),
        Phase(
            id = "production",
            title = "Phase 2: Production",
            description = "Creating professional-grade content with zero budget.",
            tasks = listOf(
                RoadmapTask(
                    id = "p1",
                    text = "Recording Setup",
                    description = "Learn to use Audacity for high-quality audio recording and editing.",
                    completed = false,
                    resourceName = "Audacity",
                    resourceUrl = "https://www.audacityteam.org/",
                ),
                RoadmapTask(
                    id = "p2",
                    text = "Record Episode 0",
                    description = "Introduce yourself and the \"Off Task\" concept. Keep it under 15 minutes.",
                    completed = false,
                ),
                RoadmapTask(
                    id = "p3",
                    text = "The \"Shorts\" Strategy",
                    description = "Identify 3 \"Hot Topic\" hooks from your episode to turn into vertical video.",
                    completed = false,
                ),
            ),
        ),
        Phase(
            id = "acquisition",
            title = "Phase 3: Acquisition",
            description = "Rapid listener expansion strategies.",
            tasks = listOf(
                RoadmapTask(
                    id = "a1",
                    text = "TikTok & Reels Launch",
                    description = "Post your \"Hot Topic\" clips. Focus on sociology of current events.",
                    completed = false,
                ),
                RoadmapTask(
                    id = "a2",
                    text = "Thread Engagement",
                    description = "Join psychology-focused Threads to find your initial core audience.",
                    completed = false,
                ),
                RoadmapTask(
                    id = "a3",
                    text = "Review Exchange",
                    description = "Network with other small podcasts in your niche for shout-outs.",
                    completed = false,
                ),
            ),
        ),
        Phase(
            id = "scaling",
            title = "Phase 4: Scaling",
            description = "Monetization and long-term brand development.",
            tasks = listOf(
                RoadmapTask(
                    id = "s1",
                    text = "Build a Media Kit",
                    description = "Create a one-pager showing your listener demographics and growth.",
                    completed = false,
                ),
                RoadmapTask(
                    id = "s2",
                    text = "Sponsorship Outreach",
                    description = "Identify 5 ethical brands aligned with psychology/well-being.",
                    completed = false,
                ),
                RoadmapTask(
                    id = "s3",
                    text = "Listener Community",
                    description = "Start a free Discord or newsletter for deeper sociological discussions.",
                    completed = false,
                ),
            ),
        ),
    )

    val INITIAL_EPISODES: List<Episode> = listOf(
        Episode(
            id = "e1",
            title = "The Psychology of Ghosting",
            description = "Why we disappear in the digital age and the sociological impact of weak ties.",
            talkingPoints = listOf(
                "The rise of digital convenience vs human connection",
                "Attachment styles in online dating",
                "The \"Disposable Person\" phenomenon in sociology",
            ),
            sociologyHooks = "How platform design influences empathy decay.",
            status = EpisodeStatus.READY,
            scriptOutline = "",
        ),
    )

    val RESOURCE_VAULT: List<ResourceItem> = listOf(
        ResourceItem(
            name = "Spotify for Podcasters",
            category = "Distribution",
            description = "The standard free tool for hosting and distributing to all platforms.",
            url = "https://podcasters.spotify.com/",
        ),
        ResourceItem(
            name = "Audacity",
            category = "Editing",
            description = "Powerful, open-source audio editor for professional sound.",
            url = "https://www.audacityteam.org/",
        ),
        ResourceItem(
            name = "Canva",
            category = "Design",
            description = "Essential for podcast art, social media clips, and media kits.",
            url = "https://www.canva.com/",
        ),
        ResourceItem(
            name = "CapCut",
            category = "Video",
            description = "Free video editor optimized for TikTok/Reels growth.",
            url = "https://www.capcut.com/",
        ),
    )
}
