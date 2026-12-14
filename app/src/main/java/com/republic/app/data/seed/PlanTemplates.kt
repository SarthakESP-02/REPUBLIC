package com.republic.app.data.seed

/** Free training plan templates. Users can copy, edit or delete them. */
object PlanTemplates {

    data class TemplateExercise(val name: String, val sets: Int, val reps: String)
    data class TemplateDay(val title: String, val focus: String, val exercises: List<TemplateExercise>)
    data class TemplatePlan(
        val key: String,
        val name: String,
        val description: String,
        val daysPerWeek: Int,
        val level: String,
        val days: List<TemplateDay>,
    )

    private fun e(name: String, sets: Int, reps: String) = TemplateExercise(name, sets, reps)

    val all: List<TemplatePlan> = listOf(
        TemplatePlan(
            key = "full_body",
            name = "Full Body",
            description = "Three balanced sessions per week. A reliable base for steady progress.",
            daysPerWeek = 3,
            level = "Beginner",
            days = listOf(
                TemplateDay("Day 1 · Push focus", "Chest · Shoulders · Triceps", listOf(
                    e("Goblet Squat", 3, "10"), e("Dumbbell Bench Press", 3, "10"),
                    e("Seated Cable Row", 3, "12"), e("Dumbbell Shoulder Press", 3, "10"),
                    e("Triceps Pushdown", 2, "12"), e("Plank", 3, "40 s"),
                )),
                TemplateDay("Day 2 · Pull focus", "Back · Biceps · Core", listOf(
                    e("Romanian Deadlift", 3, "8"), e("Lat Pulldown", 3, "10"),
                    e("Push-Up", 3, "12"), e("Dumbbell Hammer Curl", 3, "12"),
                    e("Dead Bug", 3, "10"), e("Calf Stretch", 2, "30 s"),
                )),
                TemplateDay("Day 3 · Legs & carry", "Legs · Glutes · Core", listOf(
                    e("Leg Press", 3, "12"), e("Hip Thrust", 3, "10"),
                    e("Lunge", 3, "10 / leg"), e("Lateral Raise", 3, "12"),
                    e("Russian Twist", 2, "20"), e("Child's Pose", 2, "45 s"),
                )),
            ),
        ),
        TemplatePlan(
            key = "upper_lower",
            name = "Upper / Lower",
            description = "Four sessions split into upper and lower body. Good balance of volume and recovery.",
            daysPerWeek = 4,
            level = "Intermediate",
            days = listOf(
                TemplateDay("Upper A", "Chest · Back · Shoulders", listOf(
                    e("Barbell Bench Press", 4, "6-8"), e("Barbell Row", 4, "8"),
                    e("Dumbbell Shoulder Press", 3, "10"), e("Lat Pulldown", 3, "10"),
                    e("Triceps Pushdown", 3, "12"), e("Dumbbell Hammer Curl", 3, "12"),
                )),
                TemplateDay("Lower A", "Squat · Hamstrings · Calves", listOf(
                    e("Back Squat", 4, "6-8"), e("Romanian Deadlift", 3, "8"),
                    e("Leg Extension", 3, "12"), e("Standing Calf Raise", 4, "12"),
                    e("Plank", 3, "45 s"),
                )),
                TemplateDay("Upper B", "Back · Chest · Arms", listOf(
                    e("Pull-Up", 3, "6-8"), e("Incline Dumbbell Press", 3, "10"),
                    e("Seated Cable Row", 3, "12"), e("Face Pull", 3, "15"),
                    e("Cable Curl", 3, "12"), e("Overhead Triceps Extension", 3, "12"),
                )),
                TemplateDay("Lower B", "Hinge · Glutes · Core", listOf(
                    e("Deadlift", 3, "5"), e("Bulgarian Split Squat", 3, "8 / leg"),
                    e("Hip Thrust", 3, "10"), e("Cable Woodchop", 3, "12"),
                    e("Hip Flexor Stretch", 2, "30 s"),
                )),
            ),
        ),
        TemplatePlan(
            key = "push_pull_legs",
            name = "Push / Pull / Legs",
            description = "Classic three day split. Repeat the cycle for six sessions or keep three for recovery.",
            daysPerWeek = 6,
            level = "Advanced",
            days = listOf(
                TemplateDay("Push", "Chest · Shoulders · Triceps", listOf(
                    e("Barbell Bench Press", 4, "5-8"), e("Overhead Press", 3, "6-8"),
                    e("Incline Dumbbell Press", 3, "10"), e("Lateral Raise", 3, "15"),
                    e("Triceps Pushdown", 3, "12"), e("Close Grip Push-Up", 2, "12"),
                )),
                TemplateDay("Pull", "Back · Biceps · Rear delts", listOf(
                    e("Pull-Up", 4, "6-8"), e("Barbell Row", 3, "8"),
                    e("Face Pull", 3, "15"), e("Rear Delt Fly", 3, "15"),
                    e("Barbell Curl", 3, "10"), e("Dumbbell Hammer Curl", 2, "12"),
                )),
                TemplateDay("Legs", "Quads · Hamstrings · Calves", listOf(
                    e("Back Squat", 4, "5-8"), e("Romanian Deadlift", 3, "8"),
                    e("Leg Press", 3, "12"), e("Leg Extension", 3, "15"),
                    e("Standing Calf Raise", 4, "15"), e("Hanging Leg Raise", 3, "10"),
                )),
            ),
        ),
        TemplatePlan(
            key = "general_fitness",
            name = "General Fitness",
            description = "A friendly mix of strength, cardio and mobility for everyday health.",
            daysPerWeek = 3,
            level = "Beginner",
            days = listOf(
                TemplateDay("Strength", "Full body", listOf(
                    e("Goblet Squat", 3, "10"), e("Push-Up", 3, "10"),
                    e("Single Arm Dumbbell Row", 3, "10"), e("Glute Bridge", 3, "12"),
                    e("Plank", 2, "30 s"),
                )),
                TemplateDay("Cardio", "Steady effort", listOf(
                    e("Incline Walk", 1, "25 min"), e("Stationary Bike", 1, "15 min"),
                    e("Cat Cow", 2, "8"), e("Hip Flexor Stretch", 2, "30 s"),
                )),
                TemplateDay("Mobility", "Move well", listOf(
                    e("World's Greatest Stretch", 2, "5 / side"), e("Thoracic Rotation", 2, "8 / side"),
                    e("Hamstring Stretch", 2, "30 s"), e("Child's Pose", 2, "45 s"),
                )),
            ),
        ),
        TemplatePlan(
            key = "beginner_strength",
            name = "Beginner Strength",
            description = "Learn the main lifts with simple progressions and generous rest.",
            daysPerWeek = 3,
            level = "Beginner",
            days = listOf(
                TemplateDay("Session A", "Squat · Push · Row", listOf(
                    e("Goblet Squat", 3, "8"), e("Dumbbell Bench Press", 3, "8"),
                    e("Seated Cable Row", 3, "10"), e("Plank", 2, "30 s"),
                )),
                TemplateDay("Session B", "Hinge · Press · Pulldown", listOf(
                    e("Romanian Deadlift", 3, "8"), e("Dumbbell Shoulder Press", 3, "8"),
                    e("Lat Pulldown", 3, "10"), e("Dead Bug", 2, "8"),
                )),
                TemplateDay("Session C", "Legs · Pull · Core", listOf(
                    e("Leg Press", 3, "10"), e("Single Arm Dumbbell Row", 3, "10"),
                    e("Push-Up", 2, "8"), e("Russian Twist", 2, "16"),
                )),
            ),
        ),
        TemplatePlan(
            key = "mobility",
            name = "Mobility",
            description = "Short sessions that keep hips, shoulders and spine moving well.",
            daysPerWeek = 3,
            level = "Beginner",
            days = listOf(
                TemplateDay("Hips", "Hip mobility", listOf(
                    e("Hip Flexor Stretch", 3, "30 s"), e("World's Greatest Stretch", 3, "5 / side"),
                    e("Glute Bridge", 2, "12"), e("Cat Cow", 2, "10"),
                )),
                TemplateDay("Shoulders", "Upper body mobility", listOf(
                    e("Shoulder Dislocate", 3, "10"), e("Thoracic Rotation", 3, "8 / side"),
                    e("Child's Pose", 2, "45 s"), e("Face Pull", 2, "15"),
                )),
                TemplateDay("Full body", "Flowing session", listOf(
                    e("Cat Cow", 2, "10"), e("Hamstring Stretch", 2, "30 s"),
                    e("Calf Stretch", 2, "30 s"), e("Child's Pose", 2, "60 s"),
                )),
            ),
        ),
        TemplatePlan(
            key = "flexibility",
            name = "Flexibility",
            description = "Longer static holds. Breathe slowly and never push into pain.",
            daysPerWeek = 4,
            level = "Beginner",
            days = listOf(
                TemplateDay("Lower body", "Hamstrings · Calves", listOf(
                    e("Hamstring Stretch", 3, "45 s"), e("Calf Stretch", 3, "45 s"),
                    e("Hip Flexor Stretch", 2, "45 s"),
                )),
                TemplateDay("Upper body", "Chest · Shoulders", listOf(
                    e("Shoulder Dislocate", 3, "12"), e("Thoracic Rotation", 3, "40 s"),
                    e("Child's Pose", 2, "60 s"),
                )),
                TemplateDay("Recovery flow", "Gentle movement", listOf(
                    e("Cat Cow", 3, "10"), e("Child's Pose", 3, "60 s"),
                    e("Hamstring Stretch", 2, "45 s"),
                )),
            ),
        ),
    )
}
