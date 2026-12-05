package com.example.model

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Offline rule-based Personal Fitness Coach engine.
 * - Generates safe pre-run warm-up, post-run cool-down, and 7-day runner strength plans.
 * - Dynamically adjusts volume based on daily GPS running load, intensity, goal, and recovery.
 * - Rotates Indian Veg & Non-Veg meals avoiding recently served meal titles.
 * - Suggests monthly-budget-friendly Indian high-protein food alternatives.
 */
object FitnessCoachEngine {

    fun buildPreRunWarmup(intensity: WorkoutIntensity): List<CoachExercise> {
        val baseDur = when (intensity) {
            WorkoutIntensity.LIGHT -> 30
            WorkoutIntensity.MODERATE -> 40
            WorkoutIntensity.INTENSE -> 45
        }
        return listOf(
            CoachExercise(
                id = "wu_ankle",
                name = "Ankle Mobility Circles",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.ANKLE_MOBILITY,
                durationSec = baseDur,
                targetMuscles = "Ankles • Achilles • Calves",
                instructions = listOf(
                    "Stand tall holding a wall if needed and lift one foot slightly off the ground.",
                    "Draw slow, full-range circles with your toes—15s clockwise, 15s counter-clockwise per ankle."
                ),
                safetyCue = "Keep rotations smooth and pain-free; never force stiff joints."
            ),
            CoachExercise(
                id = "wu_hip_circles",
                name = "Standing Hip Openers",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.HIP_CIRCLES,
                durationSec = baseDur,
                targetMuscles = "Hip Flexors • Glute Medius",
                instructions = listOf(
                    "Raise your right knee to waist height, rotate it outward smoothly, and step down.",
                    "Alternate left and right legs with steady posture and engaged core."
                ),
                safetyCue = "Avoid twisting your lower back; move strictly from the hip joint."
            ),
            CoachExercise(
                id = "wu_leg_swings",
                name = "Dynamic Leg Swings",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.LEG_SWINGS,
                durationSec = baseDur,
                targetMuscles = "Hamstrings • Hip Flexors",
                instructions = listOf(
                    "Lightly support one hand on a wall or rail for balance.",
                    "Swing the outside leg forward and back in a controlled pendulum motion, then switch halfway."
                ),
                safetyCue = "Start with gentle range and build gradually—do not kick aggressively."
            ),
            CoachExercise(
                id = "wu_lunge_twist",
                name = "Walking Lunge & Torso Twist",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.WALKING_LUNGE,
                durationSec = baseDur + 5,
                targetMuscles = "Quads • Glutes • Thoracic Spine",
                instructions = listOf(
                    "Step forward into a comfortable lunge with front knee stacked over ankle.",
                    "Gently rotate your upper torso toward the front leg, return center, and step forward."
                ),
                safetyCue = "Keep front knee tracking over middle toes; never slam back knee onto ground."
            ),
            CoachExercise(
                id = "wu_high_knees",
                name = "High Knees March / Skip",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.HIGH_KNEES,
                durationSec = baseDur,
                targetMuscles = "Hip Flexors • Calves • Cardio Primer",
                instructions = listOf(
                    "Drive knees rhythmically to hip height while pumping bent arms at 90 degrees.",
                    "Land softly on the balls of your feet to prime running cadence."
                ),
                safetyCue = "Use a brisk march if you prefer low-impact warm-up."
            ),
            CoachExercise(
                id = "wu_butt_kicks",
                name = "Light Butt Kicks",
                category = ExerciseCategory.PRE_RUN_WARMUP,
                poseType = VisualPoseType.BUTT_KICKS,
                durationSec = baseDur,
                targetMuscles = "Hamstrings • Quads • Cadence",
                instructions = listOf(
                    "Jog lightly in place while pulling heels smoothly toward your glutes.",
                    "Maintain an upright torso with relaxed shoulders."
                ),
                safetyCue = "Keep foot contacts light and springy to awaken tendons safely."
            )
        )
    }

    fun buildPostRunCooldown(): List<CoachExercise> = listOf(
        CoachExercise(
            id = "cd_calf",
            name = "Runner's Calf Wall Stretch",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.CALF_STRETCH,
            durationSec = 45,
            targetMuscles = "Gastrocnemius • Soleus • Achilles",
            instructions = listOf(
                "Place hands against a wall, step one foot back keeping the heel flat on the floor.",
                "Lean forward gently for 22s per leg until you feel a comfortable calf stretch."
            ),
            safetyCue = "Hold steady without bouncing; breathe deeply to release tension."
        ),
        CoachExercise(
            id = "cd_quad",
            name = "Standing Quad Stretch",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.QUAD_STRETCH,
            durationSec = 45,
            targetMuscles = "Quadriceps • Hip Flexors",
            instructions = listOf(
                "Hold a wall for support, bend one knee and gently draw your ankle toward your glutes.",
                "Keep both knees close together and switch sides halfway."
            ),
            safetyCue = "Tuck your pelvis slightly instead of overarching your lower back."
        ),
        CoachExercise(
            id = "cd_hamstring",
            name = "Standing Hamstring Hinge",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.HAMSTRING_STRETCH,
            durationSec = 45,
            targetMuscles = "Hamstrings • Posterior Chain",
            instructions = listOf(
                "Extend one heel slightly forward with toes lifted and a micro-bend in the knee.",
                "Hinge forward from the hips with a flat back; switch legs halfway."
            ),
            safetyCue = "Never lock the knee joint or round the spine sharply."
        ),
        CoachExercise(
            id = "cd_hip_flexor",
            name = "Kneeling Hip Flexor Stretch",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.HIP_FLEXOR_STRETCH,
            durationSec = 50,
            targetMuscles = "Psoas • Hip Flexors • Quads",
            instructions = listOf(
                "Kneel on a mat/cushion in a half-kneeling stance and gently shift hips forward.",
                "Squeeze the rear glute to deepen the front-hip stretch; switch at 25 seconds."
            ),
            safetyCue = "Use a folded towel under the back knee for comfort."
        ),
        CoachExercise(
            id = "cd_glute_fig4",
            name = "Figure-4 Glute & Piriformis",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.GLUTE_FIGURE_FOUR,
            durationSec = 50,
            targetMuscles = "Glutes • Piriformis • Outer Hips",
            instructions = listOf(
                "Lie on your back, cross right ankle over left thigh, and draw left knee gently toward chest.",
                "Hold 25 seconds with relaxed shoulders, then repeat on the opposite side."
            ),
            safetyCue = "Keep your head resting comfortably on the floor."
        ),
        CoachExercise(
            id = "cd_child_pose",
            name = "Child's Pose & Recovery Breathing",
            category = ExerciseCategory.POST_RUN_COOLDOWN,
            poseType = VisualPoseType.CHILD_POSE_BREATH,
            durationSec = 60,
            targetMuscles = "Lower Back • Nervous System Recovery",
            instructions = listOf(
                "Sit hips back toward heels with arms extended forward and forehead relaxed.",
                "Inhale slowly for 4 seconds, hold 2 seconds, exhale 6 seconds to lower heart rate."
            ),
            safetyCue = "Widen knees slightly if you want a deeper hip release."
        )
    )

    fun buildWeeklyStrengthPlan(
        goal: FitnessGoal,
        intensity: WorkoutIntensity,
        todayRunKm: Double,
        recoveryScore: Int
    ): List<StrengthDayPlan> {
        val sets = when (intensity) {
            WorkoutIntensity.LIGHT -> 2
            WorkoutIntensity.MODERATE -> 3
            WorkoutIntensity.INTENSE -> if (recoveryScore < 60) 3 else 4
        }
        val repSuffix = when (goal) {
            FitnessGoal.LEAN_MUSCLE -> "8–12 slow controlled reps"
            FitnessGoal.FAT_LOSS -> "12–16 steady tempo reps"
            FitnessGoal.ENDURANCE_PERFORMANCE -> "15–20 endurance reps"
            FitnessGoal.MAINTENANCE -> "10–15 clean reps"
        }
        val holdSec = when (intensity) {
            WorkoutIntensity.LIGHT -> 30
            WorkoutIntensity.MODERATE -> 45
            WorkoutIntensity.INTENSE -> 55
        }
        val restSec = when (goal) {
            FitnessGoal.LEAN_MUSCLE -> 60
            FitnessGoal.FAT_LOSS -> 35
            else -> 45
        }

        // Safety guardrail: if user ran heavy (>= 8km) today or recovery < 55, dial today's leg volume safely
        val todayDayOfWeek = currentDayOfWeekMon1ToSun7()
        val highFatigueToday = todayRunKm >= 8.0 || recoveryScore < 55

        val monLegs = StrengthDayPlan(
            dayOfWeekIndex = 1,
            dayShort = "Mon",
            title = if (todayDayOfWeek == 1 && highFatigueToday) "Legs (Recovery-Adjusted Light)" else "Legs & Glute Power",
            focusCategory = ExerciseCategory.STRENGTH_LEGS,
            estimatedMinutes = if (todayDayOfWeek == 1 && highFatigueToday) 15 else 24,
            safetyAdjusted = todayDayOfWeek == 1 && highFatigueToday,
            coachTip = if (todayDayOfWeek == 1 && highFatigueToday) {
                "Safety auto-adjust: reduced leg sets because of today's run load/recovery score."
            } else {
                "Strong glutes and quads protect runner knees and boost stride power."
            },
            exercises = listOf(
                CoachExercise(
                    id = "str_squat",
                    name = "Tempo Bodyweight / Goblet Squats",
                    category = ExerciseCategory.STRENGTH_LEGS,
                    poseType = VisualPoseType.SQUAT,
                    durationSec = 45,
                    sets = if (todayDayOfWeek == 1 && highFatigueToday) 2 else sets,
                    repsHint = repSuffix,
                    restSec = restSec,
                    targetMuscles = "Quads • Glutes • Core",
                    instructions = listOf(
                        "Stand feet shoulder-width apart, brace core, and sit hips back cleanly.",
                        "Lower for 2 seconds, pause at parallel, and drive through mid-foot to stand."
                    ),
                    safetyCue = "Keep knees tracking over toes; stop depth before lower back rounds."
                ),
                CoachExercise(
                    id = "str_split_squat",
                    name = "Split Squats / Reverse Lunges",
                    category = ExerciseCategory.STRENGTH_LEGS,
                    poseType = VisualPoseType.SPLIT_SQUAT,
                    durationSec = 50,
                    sets = if (todayDayOfWeek == 1 && highFatigueToday) 2 else sets,
                    repsHint = "10 reps per leg",
                    restSec = restSec,
                    targetMuscles = "Unilateral Quads • Glutes • Balance",
                    instructions = listOf(
                        "Step one foot back into a staggered stance with torso tall.",
                        "Lower back knee gently toward the floor and drive up through front heel."
                    ),
                    safetyCue = "Single-leg strength fixes running imbalances; hold a chair if needed."
                ),
                CoachExercise(
                    id = "str_bridge",
                    name = "Glute Bridges (Single or Double Leg)",
                    category = ExerciseCategory.STRENGTH_LEGS,
                    poseType = VisualPoseType.GLUTE_BRIDGE,
                    durationSec = 45,
                    sets = sets,
                    repsHint = "15 controlled reps",
                    restSec = 30,
                    targetMuscles = "Glutes • Hamstrings • Pelvis",
                    instructions = listOf(
                        "Lie on back with knees bent and heels close to glutes.",
                        "Drive through heels to lift hips into a straight shoulder-to-knee line; squeeze 2s at top."
                    ),
                    safetyCue = "Avoid hyperextending lower back; squeeze glutes at top."
                ),
                CoachExercise(
                    id = "str_calf",
                    name = "Slow Eccentric Calf Raises",
                    category = ExerciseCategory.STRENGTH_LEGS,
                    poseType = VisualPoseType.CALF_RAISE,
                    durationSec = 45,
                    sets = sets,
                    repsHint = "15–20 reps",
                    restSec = 30,
                    targetMuscles = "Calves • Achilles Tendon",
                    instructions = listOf(
                        "Rise smoothly onto balls of feet and pause 1 second at top.",
                        "Lower heels slowly over 3 seconds to build resilient runner tendons."
                    ),
                    safetyCue = "Lightly touch a wall for balance to keep ankles stacked straight."
                ),
                CoachExercise(
                    id = "str_wallsit",
                    name = "Isometric Wall Sit",
                    category = ExerciseCategory.STRENGTH_LEGS,
                    poseType = VisualPoseType.WALL_SIT,
                    durationSec = holdSec,
                    sets = 2,
                    repsHint = "${holdSec}s isometric hold",
                    restSec = 40,
                    targetMuscles = "Quad Endurance • Knee Tendons",
                    instructions = listOf(
                        "Slide back down a flat wall until knees are comfortably bent (60–90°).",
                        "Press lower back gently into wall and breathe steadily."
                    ),
                    safetyCue = "Never let knees collapse inward; stand up early if sharp knee pain occurs."
                )
            )
        )

        val tueCore = StrengthDayPlan(
            dayOfWeekIndex = 2,
            dayShort = "Tue",
            title = "Core & Runner Stability",
            focusCategory = ExerciseCategory.STRENGTH_CORE,
            estimatedMinutes = 18,
            coachTip = "A rock-solid core prevents late-run posture slump and saves running energy.",
            exercises = listOf(
                CoachExercise(
                    id = "core_plank",
                    name = "Forearm Plank",
                    category = ExerciseCategory.STRENGTH_CORE,
                    poseType = VisualPoseType.PLANK,
                    durationSec = holdSec,
                    sets = sets,
                    repsHint = "${holdSec}s solid hold",
                    restSec = 30,
                    targetMuscles = "Transverse Abdominis • Shoulders • Glutes",
                    instructions = listOf(
                        "Place elbows directly under shoulders and form a straight line from head to heels.",
                        "Brace ribs down and squeeze glutes lightly while breathing normally."
                    ),
                    safetyCue = "Drop to knees immediately if lower back begins to sag."
                ),
                CoachExercise(
                    id = "core_deadbug",
                    name = "Controlled Dead Bug",
                    category = ExerciseCategory.STRENGTH_CORE,
                    poseType = VisualPoseType.DEAD_BUG,
                    durationSec = 45,
                    sets = sets,
                    repsHint = "10 slow alternating reps",
                    restSec = 30,
                    targetMuscles = "Deep Core • Spine Stabilizers",
                    instructions = listOf(
                        "Lie on back with arms straight up and knees bent 90° above hips.",
                        "Press lower back flat into floor as you slowly extend opposite arm and leg."
                    ),
                    safetyCue = "Stop extending your leg if your lower back arches off the mat."
                ),
                CoachExercise(
                    id = "core_sideplank",
                    name = "Side Plank (Left & Right)",
                    category = ExerciseCategory.STRENGTH_CORE,
                    poseType = VisualPoseType.SIDE_PLANK,
                    durationSec = (holdSec - 10).coerceAtLeast(25),
                    sets = 2,
                    repsHint = "Hold each side evenly",
                    restSec = 25,
                    targetMuscles = "Obliques • Glute Medius • Hip Stability",
                    instructions = listOf(
                        "Stack elbow under shoulder and lift hips into a crisp side line.",
                        "Keep chest open and avoid letting top hip roll forward."
                    ),
                    safetyCue = "Bend the bottom knee for a safe, effective beginner modification."
                ),
                CoachExercise(
                    id = "core_birddog",
                    name = "Bird-Dog Balance",
                    category = ExerciseCategory.STRENGTH_CORE,
                    poseType = VisualPoseType.BIRD_DOG,
                    durationSec = 45,
                    sets = sets,
                    repsHint = "12 alternating reps",
                    restSec = 25,
                    targetMuscles = "Lower Back • Glutes • Core",
                    instructions = listOf(
                        "Start on hands and knees with neutral spine.",
                        "Extend opposite arm and heel smoothly without shifting hips, hold 2s, switch."
                    ),
                    safetyCue = "Think 'reach long' rather than lifting your leg too high."
                )
            )
        )

        val wedRecovery = StrengthDayPlan(
            dayOfWeekIndex = 3,
            dayShort = "Wed",
            title = "Active Mobility & Recovery Flow",
            focusCategory = ExerciseCategory.ACTIVE_RECOVERY,
            estimatedMinutes = 12,
            coachTip = "Mid-week mobility restores ankle and hip range so your weekend runs feel effortless.",
            exercises = buildPostRunCooldown().take(4)
        )

        val thuAbs = StrengthDayPlan(
            dayOfWeekIndex = 4,
            dayShort = "Thu",
            title = "Abs & Anti-Rotation Conditioning",
            focusCategory = ExerciseCategory.STRENGTH_ABS,
            estimatedMinutes = 18,
            coachTip = "Controlled tempo abs protect your spine and sharpen sprint acceleration.",
            exercises = listOf(
                CoachExercise(
                    id = "abs_bicycle",
                    name = "Slow Bicycle Crunches",
                    category = ExerciseCategory.STRENGTH_ABS,
                    poseType = VisualPoseType.BICYCLE_CRUNCH,
                    durationSec = 40,
                    sets = sets,
                    repsHint = "16 controlled twists",
                    restSec = 30,
                    targetMuscles = "Upper Abs • Obliques",
                    instructions = listOf(
                        "Fingertips lightly behind ears; rotate opposite shoulder toward opposite knee.",
                        "Extend the other leg straight out at 45° with deliberate control."
                    ),
                    safetyCue = "Never yank your neck with your hands; rotate from your ribcage."
                ),
                CoachExercise(
                    id = "abs_climber",
                    name = "Steady Mountain Climbers",
                    category = ExerciseCategory.STRENGTH_ABS,
                    poseType = VisualPoseType.MOUNTAIN_CLIMBER,
                    durationSec = 35,
                    sets = sets,
                    repsHint = "35s rhythmic drive",
                    restSec = 35,
                    targetMuscles = "Lower Abs • Hip Flexors • Cardio",
                    instructions = listOf(
                        "Start in a high plank with hands stacked under shoulders.",
                        "Drive knees alternately toward chest while keeping hips level."
                    ),
                    safetyCue = "Slow down if hips bounce up and down."
                ),
                CoachExercise(
                    id = "abs_legraise",
                    name = "Bent-Knee / Lying Leg Raises",
                    category = ExerciseCategory.STRENGTH_ABS,
                    poseType = VisualPoseType.LEG_RAISE,
                    durationSec = 40,
                    sets = sets,
                    repsHint = "10–14 slow reps",
                    restSec = 35,
                    targetMuscles = "Lower Abdominals • Hip Flexors",
                    instructions = listOf(
                        "Place hands gently beside hips and press lower back into the mat.",
                        "Lower legs slowly until just above the floor, then lift smoothly."
                    ),
                    safetyCue = "Bend knees slightly to keep your lower back protected."
                ),
                CoachExercise(
                    id = "abs_plank_hold",
                    name = "High Plank Finisher",
                    category = ExerciseCategory.STRENGTH_ABS,
                    poseType = VisualPoseType.PLANK,
                    durationSec = holdSec,
                    sets = 2,
                    repsHint = "${holdSec}s brace",
                    restSec = 30,
                    targetMuscles = "Full Abdominal Wall",
                    instructions = listOf(
                        "Hold a crisp high plank with palms firmly gripping the floor.",
                        "Exhale slowly while pulling belly button gently toward spine."
                    ),
                    safetyCue = "Stop early if form breaks; quality always beats duration."
                )
            )
        )

        val friFullBody = StrengthDayPlan(
            dayOfWeekIndex = 5,
            dayShort = "Fri",
            title = "Full Body Runner Strength",
            focusCategory = ExerciseCategory.STRENGTH_FULL_BODY,
            estimatedMinutes = 24,
            coachTip = "Upper-body arm drive + posterior chain balance turns you into a complete athlete.",
            exercises = listOf(
                CoachExercise(
                    id = "fb_pushup",
                    name = "Incline or Floor Push-Ups",
                    category = ExerciseCategory.STRENGTH_FULL_BODY,
                    poseType = VisualPoseType.PUSH_UP,
                    durationSec = 45,
                    sets = sets,
                    repsHint = repSuffix,
                    restSec = restSec,
                    targetMuscles = "Chest • Shoulders • Triceps • Core",
                    instructions = listOf(
                        "Hands slightly wider than shoulders, elbows angled ~45° from torso.",
                        "Lower chest smoothly toward floor/bench and press up in one solid unit."
                    ),
                    safetyCue = "Use elevated hands on a sturdy bed/bench for clean beginner reps."
                ),
                CoachExercise(
                    id = "fb_lunge",
                    name = "Alternating Reverse Lunges",
                    category = ExerciseCategory.STRENGTH_FULL_BODY,
                    poseType = VisualPoseType.WALKING_LUNGE,
                    durationSec = 50,
                    sets = sets,
                    repsHint = "12 alternating reps",
                    restSec = restSec,
                    targetMuscles = "Quads • Glutes • Hamstrings",
                    instructions = listOf(
                        "Step one leg smoothly behind you and lower with vertical front shin.",
                        "Drive back to standing tall and switch legs."
                    ),
                    safetyCue = "Reverse lunges are gentler on knees than forward lunges."
                ),
                CoachExercise(
                    id = "fb_superman",
                    name = "Superman Back Extensions",
                    category = ExerciseCategory.STRENGTH_FULL_BODY,
                    poseType = VisualPoseType.SUPERMAN_HOLD,
                    durationSec = 40,
                    sets = sets,
                    repsHint = "12 slow lifts (2s hold)",
                    restSec = 30,
                    targetMuscles = "Upper Back • Spinal Erectors • Glutes",
                    instructions = listOf(
                        "Lie face down with arms extended forward and gaze down at mat.",
                        "Gently lift chest and legs a few inches off the floor, hold 2s, lower slowly."
                    ),
                    safetyCue = "Keep neck neutral looking down—do not crane head up."
                ),
                CoachExercise(
                    id = "fb_squat_endure",
                    name = "Full-Body Squat + Reach",
                    category = ExerciseCategory.STRENGTH_FULL_BODY,
                    poseType = VisualPoseType.SQUAT,
                    durationSec = 45,
                    sets = sets,
                    repsHint = "15 rhythmic reps",
                    restSec = restSec,
                    targetMuscles = "Full Lower Body • Shoulders • Stamina",
                    instructions = listOf(
                        "Lower into a controlled squat, then stand tall reaching both arms overhead.",
                        "Pair exhale with the upward stand for smooth cardio-strength flow."
                    ),
                    safetyCue = "Keep heels planted firmly during the bottom of every squat."
                )
            )
        )

        val satSupport = StrengthDayPlan(
            dayOfWeekIndex = 6,
            dayShort = "Sat",
            title = "Long-Run Activation & Light Core",
            focusCategory = ExerciseCategory.STRENGTH_CORE,
            estimatedMinutes = 14,
            coachTip = "Short glute + core activation keeps legs snappy without stealing energy from long runs.",
            exercises = listOf(
                monLegs.exercises[2].copy(id = "sat_bridge", sets = 2),
                tueCore.exercises[1].copy(id = "sat_deadbug", sets = 2),
                tueCore.exercises[0].copy(id = "sat_plank", sets = 2)
            )
        )

        val sunRest = StrengthDayPlan(
            dayOfWeekIndex = 7,
            dayShort = "Sun",
            title = "Rest & Deep Stretch Recovery",
            focusCategory = ExerciseCategory.ACTIVE_RECOVERY,
            estimatedMinutes = 12,
            coachTip = "Muscles grow and adapt during recovery—prioritize hydration, protein, and 7.5–8h sleep.",
            exercises = buildPostRunCooldown().takeLast(4)
        )

        return listOf(monLegs, tueCore, wedRecovery, thuAbs, friFullBody, satSupport, sunRest)
    }

    /**
     * Rotating Indian Veg & Non-Veg Daily Diet Generator with anti-repetition memory.
     * Scales portions cleanly to today's run-adjusted targets and daily INR budget.
     */
    fun generateFreshOfflineDualDiet(
        targets: DailyNutritionTargets,
        nutritionProfile: NutritionProfile,
        coachPreferences: CoachPreferences,
        recentMealTitles: Set<String>,
        rotationSalt: Int = 0
    ): List<DualOptionMeal> {
        val scale = (targets.totalTargetCalories / 2150.0).coerceIn(0.76, 1.38)
        val noDairy = nutritionProfile.allergies.any { it.equals("Dairy", ignoreCase = true) }
        val noSoy = nutritionProfile.allergies.any { it.equals("Soy", ignoreCase = true) }
        val noPeanuts = nutritionProfile.allergies.any { it.equals("Peanuts", ignoreCase = true) }
        val noEggs = nutritionProfile.allergies.any { it.equals("Eggs", ignoreCase = true) }
        val budgetTight = coachPreferences.dailyFoodBudgetInr <= 210

        val daySeed = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) + rotationSalt

        fun pickFresh(pool: List<MealOptionDetail>, slotOffset: Int): MealOptionDetail {
            val safePool = pool.filter { item ->
                val txt = "${item.title} ${item.itemsWithGrams}".lowercase(Locale.US)
                (!noDairy || ("paneer" !in txt && "dahi" !in txt && "curd" !in txt && "milk" !in txt && "whey" !in txt)) &&
                    (!noSoy || ("soya" !in txt && "tofu" !in txt)) &&
                    (!noPeanuts || "peanut" !in txt) &&
                    (!noEggs || "egg" !in txt)
            }.ifEmpty { pool }

            val budgetPool = if (budgetTight) {
                safePool.filter { it.approxInrCost <= 65 }.ifEmpty { safePool }
            } else safePool

            val nonRepeated = budgetPool.filter { it.title !in recentMealTitles }
            val candidates = nonRepeated.ifEmpty { budgetPool }
            val chosen = candidates[(daySeed + slotOffset) % candidates.size]
            return scaleMeal(chosen, scale)
        }

        val vegBreakfastPool = listOf(
            MealOptionDetail("Paneer Stuffed Besan Chilla & Dahi", "Besan (70g), Low-Fat Paneer (100g), Homemade Dahi (150g), Spinach-Onion (50g)", 505, 33.5, 48.0, 17.5, 48, 370),
            MealOptionDetail("High-Protein Oats & Roasted Chana Bowl", "Rolled Oats (60g), Double-Toned Milk (250ml), Roasted Chana (40g), 1 Banana (110g)", 520, 24.5, 84.0, 9.5, 38, 460),
            MealOptionDetail("Sprouted Moong Dal Chilla & Mint Chutney", "Green Moong Sprouts (120g), Besan (65g), Poha (50g), Cucumber Salad (80g)", 475, 26.0, 76.0, 6.5, 32, 315),
            MealOptionDetail("Soya Keema Vegetable Poha", "Flattened Rice Poha (65g dry), Soya Granules (45g dry), Peas & Onion (60g), Lemon", 460, 28.0, 74.0, 4.5, 28, 280),
            MealOptionDetail("Moong Dal Idli & Hung Curd Dip", "Moong Dal Batter Idli (180g / 4 pcs), Hung Curd (120g), Sambar (150ml)", 485, 26.5, 68.0, 10.0, 42, 450)
        )
        val nonVegBreakfastPool = listOf(
            MealOptionDetail("Masala Egg Bhurji & Whole Wheat Roti", "3 Whole Eggs (150g), 2 Egg Whites (66g), 2 Wheat Rotis (70g), Onion-Tomato (60g)", 495, 33.0, 44.0, 19.0, 42, 346),
            MealOptionDetail("Boiled Eggs & Masala Oats Bowl", "3 Boiled Eggs (150g), 2 Egg Whites (66g), Rolled Oats (55g), Veggies (60g)", 505, 34.0, 42.0, 20.0, 44, 331),
            MealOptionDetail("Chicken Keema Omelette & Toast/Poha", "Minced Chicken Breast (90g), 2 Whole Eggs (100g), Vegetable Poha (140g cooked)", 510, 38.5, 41.0, 18.5, 58, 330),
            MealOptionDetail("Egg White Paneer/Veg Omelette & Dalia", "5 Egg Whites (165g), 1 Whole Egg (50g), Broken Wheat Dalia (200g cooked)", 475, 32.0, 50.0, 12.0, 46, 415)
        )

        val vegPrePool = listOf(
            MealOptionDetail("Banana & Roasted Chana Fuel", "1 Large Banana (120g), Bhuna Chana (35g), Black Coffee / Water (250ml)", 235, 8.0, 45.0, 2.5, 16, 155),
            MealOptionDetail("Boiled Sweet Potato & Chana Sattu", "Boiled Sweet Potato (150g), Sattu Drink (25g in 250ml water + pinch salt)", 225, 7.5, 46.0, 1.5, 20, 175),
            MealOptionDetail("Banana, Dates & Peanut Energy Bite", "1 Banana (115g), 2 Dates (16g), Roasted Peanuts (20g)", 255, 6.8, 40.0, 9.8, 18, 151)
        )
        val nonVegPrePool = listOf(
            MealOptionDetail("Banana & 2 Boiled Egg Whites", "1 Large Banana (120g), 2 Egg Whites (66g), Pinch of Black Salt & Water", 145, 8.5, 28.0, 0.5, 22, 186),
            MealOptionDetail("Sweet Potato & 1 Boiled Egg", "Boiled Sweet Potato (140g), 1 Whole Boiled Egg (50g), Hydration (250ml)", 200, 8.5, 29.0, 5.5, 22, 190),
            MealOptionDetail("Poha Light Carb Cup & Egg Whites", "Light Poha (120g cooked), 2 Boiled Egg Whites (66g)", 195, 10.5, 31.0, 3.0, 24, 186)
        )

        val vegPostPool = listOf(
            MealOptionDetail("Spiced Soya Chunks & Lemon Sattu", "Boiled Soya Chunks (50g dry), Chana Sattu (40g), Lemon & Black Salt in 350ml Water", 325, 34.5, 41.0, 2.3, 24, 90),
            MealOptionDetail("Hung Curd & Roasted Chana Recovery Bowl", "Hung Curd (180g), Roasted Chana (45g), 1 Banana (100g)", 415, 26.0, 54.0, 10.5, 44, 325),
            MealOptionDetail("Tofu Bhurji & Sprouted Moong Chaat", "Firm Tofu (140g), Sprouted Green Moong (100g), Tomato-Coriander (50g)", 320, 30.5, 26.0, 11.5, 42, 290),
            MealOptionDetail("High-Protein Sattu & Paneer Salad", "Chana Sattu Cooler (50g), Grilled Low-Fat Paneer (100g), Lemon-Mint", 375, 31.0, 35.0, 12.0, 52, 150)
        )
        val nonVegPostPool = listOf(
            MealOptionDetail("Boiled Egg Whites & Sattu Cooler", "5 Boiled Egg Whites (165g), 1 Whole Egg (50g), Chana Sattu (40g) in 350ml Water", 315, 32.5, 26.5, 7.5, 42, 255),
            MealOptionDetail("Grilled Pepper Chicken & Banana", "Grilled Chicken Breast (130g raw weight), 1 Banana (115g), Lemon-Salt", 265, 30.5, 26.5, 3.8, 56, 245),
            MealOptionDetail("Scrambled Egg Whites & Roasted Chana", "6 Egg Whites (200g), Roasted Chana (40g), Tomato-Pepper", 255, 29.5, 24.5, 2.8, 48, 240)
        )

        val vegLunchPool = listOf(
            MealOptionDetail("Rajma, Steamed Rice & Homemade Dahi Thali", "Rajma (65g dry), Steamed Rice (180g cooked), Dahi (150g), Cucumber-Carrot Salad (100g)", 565, 25.0, 96.0, 7.5, 42, 495),
            MealOptionDetail("Kala Chana Curry, 2 Rotis & Paneer Salad", "Kala Chana (60g dry), 2 Wheat Rotis (70g), Low-Fat Paneer (75g), Salad (100g)", 575, 33.5, 78.0, 12.5, 52, 305),
            MealOptionDetail("Yellow Moong Dal, Soya Matar & Rice", "Yellow Moong Dal (50g dry), Soya Chunks (40g dry), Steamed Rice (160g cooked), Salad (100g)", 540, 37.5, 88.0, 3.5, 34, 350),
            MealOptionDetail("Dal Khichdi Power Bowl & Thick Curd", "Moong Dal (65g dry), Rice (55g dry), Hung Curd (150g), Seasonal Veg (120g)", 585, 32.0, 88.0, 9.5, 46, 390)
        )
        val nonVegLunchPool = listOf(
            MealOptionDetail("Home-Style Chicken Curry, Rice & Dal", "Chicken Breast (150g raw), Steamed Rice (180g cooked), Moong Dal (120g cooked), Salad (100g)", 580, 47.0, 72.0, 9.5, 74, 550),
            MealOptionDetail("Indian Rohu Fish Curry & 2 Phulkas + Rice", "Rohu Fish (160g raw), 2 Wheat Rotis (70g), Rice (100g cooked), Mixed Salad (100g)", 535, 40.0, 68.0, 8.5, 68, 430),
            MealOptionDetail("Egg Curry, 2 Rotis & Moong Dal", "3 Whole Boiled Eggs (150g), 2 Wheat Rotis (70g), Moong Dal (150g cooked), Salad (100g)", 590, 35.5, 66.0, 19.5, 48, 470),
            MealOptionDetail("Tandoori Chicken Bowl & Jeera Rice", "Chicken Breast (160g raw), Steamed Jeera Rice (190g cooked), Cucumber Raita (120g)", 565, 45.5, 64.0, 11.0, 76, 470)
        )

        val vegDinnerPool = listOf(
            MealOptionDetail("Low-Fat Paneer Bhurji & 2 Phulka Rotis", "Low-Fat Paneer (125g), 2 Phulka Rotis (70g), Yellow Moong Dal (120g cooked), Salad (100g)", 525, 36.5, 58.0, 15.0, 58, 415),
            MealOptionDetail("Tofu Palak / Matar Sabzi & Moong Dal", "Firm Tofu (150g), Yellow Moong Dal (45g dry), 2 Phulka Rotis (70g), Green Salad (100g)", 510, 33.5, 62.0, 13.5, 48, 365),
            MealOptionDetail("Soya Chunks Pulao & Cucumber Raita", "Soya Chunks (50g dry), Cooked Rice (160g), Homemade Curd Raita (150g), Veggies (100g)", 485, 35.5, 70.0, 6.0, 34, 460),
            MealOptionDetail("Besan Cheela, Sprouts & Warm Dal Soup", "Besan (65g), Sprouted Moong (100g), Cooked Moong Dal Soup (180g), Mixed Sabzi (100g)", 495, 29.0, 74.0, 8.5, 35, 445)
        )
        val nonVegDinnerPool = listOf(
            MealOptionDetail("Herb Grilled Chicken & Stir-Fry Sabzi", "Chicken Breast (150g raw), 2 Phulka Rotis (70g), Mixed Veg Sabzi (150g)", 465, 42.0, 48.0, 10.5, 68, 370),
            MealOptionDetail("Pan-Seared Fish & Sweet Potato Mash", "Rohu / Lean Fish (160g raw), Boiled Sweet Potato (170g), Stir-Fry Veggies (150g)", 420, 35.5, 44.0, 9.5, 65, 480),
            MealOptionDetail("Egg White Bhurji, 2 Rotis & Dal", "5 Egg Whites (165g) + 1 Whole Egg (50g), 2 Wheat Rotis (70g), Cooked Dal (120g)", 470, 37.5, 56.0, 9.5, 48, 405),
            MealOptionDetail("Light Chicken & Moong Dal Khichdi", "Chicken Breast (120g raw), Moong Dal (45g dry), Rice (45g dry), Veggies (100g)", 495, 41.0, 62.0, 7.0, 58, 310)
        )

        return listOf(
            DualOptionMeal(
                mealSlot = MealSlot.BREAKFAST,
                vegOption = pickFresh(vegBreakfastPool, 0),
                nonVegOption = pickFresh(nonVegBreakfastPool, 1),
                timingTip = "Protein + complex carbs to stabilize morning energy"
            ),
            DualOptionMeal(
                mealSlot = MealSlot.PRE_WORKOUT,
                vegOption = pickFresh(vegPrePool, 2),
                nonVegOption = pickFresh(nonVegPrePool, 3),
                timingTip = "Easy-digest fuel 45–60 min before GPS run or strength session"
            ),
            DualOptionMeal(
                mealSlot = MealSlot.POST_WORKOUT,
                vegOption = pickFresh(vegPostPool, 4),
                nonVegOption = pickFresh(nonVegPostPool, 5),
                timingTip = "Fast amino acids + electrolytes within 45 min after workout"
            ),
            DualOptionMeal(
                mealSlot = MealSlot.LUNCH,
                vegOption = pickFresh(vegLunchPool, 6),
                nonVegOption = pickFresh(nonVegLunchPool, 7),
                timingTip = "Balanced Indian thali scaled to today's ${String.format(Locale.US, "%.1f", targets.todayRunDistanceKm)} km run"
            ),
            DualOptionMeal(
                mealSlot = MealSlot.DINNER,
                vegOption = pickFresh(vegDinnerPool, 8),
                nonVegOption = pickFresh(nonVegDinnerPool, 9),
                timingTip = "Light, high-protein dinner for overnight muscle repair & deep sleep"
            )
        )
    }

    private fun scaleMeal(m: MealOptionDetail, scale: Double): MealOptionDetail = m.copy(
        calories = (m.calories * scale).roundToInt(),
        proteinGrams = ((m.proteinGrams * scale) * 10.0).roundToInt() / 10.0,
        carbsGrams = ((m.carbsGrams * scale) * 10.0).roundToInt() / 10.0,
        fatGrams = ((m.fatGrams * scale) * 10.0).roundToInt() / 10.0
    )

    /**
     * Monthly budget-based affordable Indian food alternatives ranked by protein per ₹10.
     */
    fun buildMonthlyBudgetSwaps(
        monthlyBudgetInr: Int,
        dietPreference: DietPreference,
        allergies: Set<String>
    ): List<BudgetFoodSwap> {
        val noSoy = allergies.any { it.equals("Soy", ignoreCase = true) }
        val noDairy = allergies.any { it.equals("Dairy", ignoreCase = true) }
        val noPeanuts = allergies.any { it.equals("Peanuts", ignoreCase = true) }
        val noEggs = allergies.any { it.equals("Eggs", ignoreCase = true) }

        val allSwaps = listOf(
            BudgetFoodSwap(
                expensiveItem = "1 Scoop Whey Protein (30g)",
                expensiveCostInr = 68,
                affordableAlternative = "Boiled Soya Chunks (50g dry)",
                exactGrams = 50,
                calories = 173,
                proteinGrams = 26.0,
                affordableCostInr = 12,
                isVegetarian = true,
                whyItWorks = "Saves ₹56/serving (~₹1,680/month) with 26g complete plant protein."
            ),
            BudgetFoodSwap(
                expensiveItem = "Protein Bar / Shake (60g)",
                expensiveCostInr = 75,
                affordableAlternative = "Chana Sattu (50g) + Roasted Chana (30g)",
                exactGrams = 80,
                calories = 301,
                proteinGrams = 16.4,
                affordableCostInr = 20,
                isVegetarian = true,
                whyItWorks = "Zero refined sugar, gut-friendly fiber, saves ~₹1,650/month."
            ),
            BudgetFoodSwap(
                expensiveItem = "Imported Greek Yogurt (150g)",
                expensiveCostInr = 65,
                affordableAlternative = "Homemade Hung Curd / Dahi (180g)",
                exactGrams = 180,
                calories = 175,
                proteinGrams = 16.2,
                affordableCostInr = 22,
                isVegetarian = true,
                whyItWorks = "Strain regular toned dahi overnight for thick probiotic protein at 1/3 cost."
            ),
            BudgetFoodSwap(
                expensiveItem = "Almonds / Trail Mix (30g)",
                expensiveCostInr = 34,
                affordableAlternative = "Roasted Peanuts / Moongfali (30g)",
                exactGrams = 30,
                calories = 175,
                proteinGrams = 7.7,
                affordableCostInr = 8,
                isVegetarian = true,
                whyItWorks = "More protein per 100g than almonds at 75% lower monthly cost."
            ),
            BudgetFoodSwap(
                expensiveItem = "Grilled Salmon / Exotic Fish (150g)",
                expensiveCostInr = 220,
                affordableAlternative = "3 Boiled Whole Eggs + 2 Egg Whites",
                exactGrams = 216,
                calories = 267,
                proteinGrams = 26.1,
                affordableCostInr = 35,
                isVegetarian = false,
                whyItWorks = "Gold-standard bioavailability & B12 at just ₹35 per meal."
            ),
            BudgetFoodSwap(
                expensiveItem = "Lean Steak / Mutton (150g)",
                expensiveCostInr = 165,
                affordableAlternative = "Skinless Chicken Breast (150g raw)",
                exactGrams = 150,
                calories = 180,
                proteinGrams = 33.8,
                affordableCostInr = 55,
                isVegetarian = false,
                whyItWorks = "34g ultra-lean protein with under 4g fat—best non-veg rupee efficiency."
            ),
            BudgetFoodSwap(
                expensiveItem = "Store-Bought Paneer (120g)",
                expensiveCostInr = 54,
                affordableAlternative = "Yellow Moong Dal (60g) + Kala Chana (40g)",
                exactGrams = 100,
                calories = 353,
                proteinGrams = 22.6,
                affordableCostInr = 18,
                isVegetarian = true,
                whyItWorks = "Great fit for a ₹$monthlyBudgetInr/mo budget with steady runner carbs."
            )
        )

        return allSwaps.filter { swap ->
            val dietOk = if (dietPreference == DietPreference.VEG) swap.isVegetarian else true
            val text = swap.affordableAlternative.lowercase(Locale.US)
            val allergyOk = (!noSoy || "soya" !in text) &&
                (!noDairy || ("curd" !in text && "dahi" !in text && "paneer" !in text)) &&
                (!noPeanuts || "peanut" !in text) &&
                (!noEggs || "egg" !in text)
            dietOk && allergyOk
        }
    }

    /**
     * Generates a complete offline rule-based Daily Performance, Nutrition & Recovery Report.
     */
    fun buildOfflineDailyReport(
        todayDateKey: String,
        runs: List<RunSession>,
        targets: DailyNutritionTargets,
        consumedCalories: Int,
        consumedProtein: Double,
        todayWaterMl: Int,
        waterGoalMl: Int,
        todaySleep: SleepLogEntry?,
        sleepGoalHours: Double,
        recovery: RecoveryRecommendation,
        completedWorkoutsToday: List<CompletedWorkoutLog>,
        nutritionProfile: NutritionProfile,
        coachPrefs: CoachPreferences
    ): SavedCoachReport {
        val todayRuns = runs.filter { RunMetricsCalculator.dateKeyFor(it.startTimeMillis) == todayDateKey }
        val todayKm = todayRuns.sumOf { it.distanceKm }
        val todayCalBurned = todayRuns.sumOf { it.caloriesBurned }.roundToInt()
        val avgPace = if (todayRuns.isNotEmpty()) {
            val totalM = todayRuns.sumOf { it.distanceMeters }
            val totalMs = todayRuns.sumOf { it.durationMillis }
            RunMetricsCalculator.calculatePaceSecPerKm(totalM, totalMs)
        } else 0.0

        val weekStart = System.currentTimeMillis() - 7L * 86_400_000L
        val last7Runs = runs.filter { it.startTimeMillis >= weekStart }
        val last7Km = last7Runs.sumOf { it.distanceKm }

        // Scores (0..100)
        val perfScore = when {
            todayKm >= 5.0 && completedWorkoutsToday.isNotEmpty() -> 96
            todayKm >= 3.0 || completedWorkoutsToday.isNotEmpty() -> 84
            recovery.isTodayRestDay -> 82
            last7Km >= 10.0 -> 72
            else -> 58
        }

        val calRatio = consumedCalories.toDouble() / targets.totalTargetCalories.coerceAtLeast(1)
        val protRatio = consumedProtein / targets.proteinGrams.coerceAtLeast(1)
        val nutritionScore = when {
            consumedCalories == 0 -> 45
            calRatio in 0.85..1.12 && protRatio >= 0.85 -> 94
            protRatio >= 0.70 -> 78
            else -> 64
        }

        val waterRatio = todayWaterMl.toDouble() / waterGoalMl.coerceAtLeast(1000)
        val sleepScoreBonus = when {
            todaySleep == null -> 0
            todaySleep.durationHours >= sleepGoalHours -> 6
            todaySleep.durationHours < 6.0 -> -10
            else -> 0
        }
        val recScore = (recovery.readinessScore + (if (waterRatio >= 0.8) 4 else -4) + sleepScoreBonus).coerceIn(35, 100)

        val headline = when {
            todayKm >= 5.0 -> "Strong Run Day — Refuel & Stretch"
            recovery.isTodayRestDay -> "Smart Rest Day — Focus on Protein & Mobility"
            completedWorkoutsToday.isNotEmpty() -> "Solid Conditioning Session Logged"
            else -> "Primed for Run + Mobility Session"
        }

        val paceLabel = if (avgPace > 0.0) RunMetricsCalculator.formatPace(avgPace) + " /km" else "No run yet today"
        val activitySummary =
            "Today: ${String.format(Locale.US, "%.2f", todayKm)} km • Pace $paceLabel • $todayCalBurned kcal GPS burn • " +
                "${completedWorkoutsToday.size} strength/mobility session(s). 7-day volume: ${String.format(Locale.US, "%.1f", last7Km)} km across ${last7Runs.size} runs."

        val remCal = (targets.totalTargetCalories - consumedCalories).coerceAtLeast(0)
        val remProt = (targets.proteinGrams - consumedProtein).coerceAtLeast(0.0).roundToInt()
        val nutritionSummary =
            "Logged $consumedCalories / ${targets.totalTargetCalories} kcal ($remCal kcal left) & " +
                "${consumedProtein.roundToInt()} / ${targets.proteinGrams}g protein (${remProt}g left). " +
                "Goal: ${nutritionProfile.fitnessGoal.shortLabel} • Daily budget: ~₹${coachPrefs.dailyFoodBudgetInr}/day."

        val sleepLabel = todaySleep?.let { "${String.format(Locale.US, "%.1f", it.durationHours)}h (${it.qualityRating}/5)" } ?: "Not logged"
        val recoverySummary =
            "Readiness $recScore% • Hydration $todayWaterMl / $waterGoalMl ml • Sleep: $sleepLabel. ${recovery.headline}."

        val actions = buildList {
            if (todayKm == 0.0 && !recovery.isTodayRestDay) {
                add("Start with the 4-minute Pre-Run Warm-Up before your GPS run to protect knees and ankles.")
            } else if (todayKm > 0.0 && completedWorkoutsToday.none { it.category == ExerciseCategory.POST_RUN_COOLDOWN }) {
                add("Complete the Post-Run Cool-Down stretch routine to speed up calf and hamstring recovery.")
            }
            if (remProt > 20) {
                add("Close your ${remProt}g protein gap affordably with 50g soya chunks (26g P), 5 egg whites (18g P), or 100g low-fat paneer (20g P).")
            } else {
                add("Protein intake is right on track—keep dinner light and nutrient-dense.")
            }
            if (waterRatio < 0.75) {
                add("Drink ${(waterGoalMl - todayWaterMl).coerceAtLeast(250)} ml more water with a pinch of lemon/electrolytes.")
            }
            if (todaySleep == null || todaySleep.durationHours < 7.0) {
                add("Aim for ${String.format(Locale.US, "%.1f", sleepGoalHours)}h sleep tonight to maximize running adaptation.")
            }
        }

        return SavedCoachReport(
            dateKey = todayDateKey,
            performanceScore = perfScore,
            nutritionScore = nutritionScore,
            recoveryScore = recScore,
            headline = headline,
            activitySummary = activitySummary,
            nutritionSummary = nutritionSummary,
            recoverySummary = recoverySummary,
            actionBullets = actions
        )
    }

    fun currentDayOfWeekMon1ToSun7(): Int {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
    }
}
