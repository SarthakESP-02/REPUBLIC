package com.republic.app.data.seed

import com.republic.app.data.db.ExerciseEntity

/** Built-in exercise library. All entries ship with the app and work offline. */
object ExerciseSeeder {

    const val CHEST = "Chest"
    const val BACK = "Back"
    const val SHOULDERS = "Shoulders"
    const val BICEPS = "Biceps"
    const val TRICEPS = "Triceps"
    const val LEGS = "Legs"
    const val GLUTES = "Glutes"
    const val CORE = "Core"
    const val CARDIO = "Cardio"
    const val MOBILITY = "Mobility"

    private fun ex(
        name: String,
        group: String,
        equipment: String,
        difficulty: String,
        instructions: String,
        tips: String = "",
    ) = ExerciseEntity(
        name = name,
        muscleGroup = group,
        equipment = equipment,
        difficulty = difficulty,
        instructions = instructions,
        tips = tips,
    )

    fun all(): List<ExerciseEntity> = listOf(
        ex(
            "Barbell Bench Press", CHEST, "Barbell", "Intermediate",
            "Lie on a flat bench with feet planted.\nGrip the bar slightly wider than shoulders.\nLower to mid-chest with control.\nPress up until arms are straight.",
            "Keep shoulder blades pulled back and wrists stacked over elbows.",
        ),
        ex(
            "Dumbbell Bench Press", CHEST, "Dumbbell", "Beginner",
            "Lie flat holding a dumbbell in each hand.\nLower the dumbbells to chest level.\nPress up and slightly inward.\nStop before the dumbbells clash.",
        ),
        ex(
            "Incline Dumbbell Press", CHEST, "Dumbbell", "Beginner",
            "Set the bench to 30 degrees.\nStart with dumbbells at shoulder height.\nPress up over the upper chest.\nLower slowly to the start.",
        ),
        ex(
            "Push-Up", CHEST, "Bodyweight", "Beginner",
            "Place hands under the shoulders.\nKeep the body in a straight line.\nLower the chest toward the floor.\nPush back up without dropping the hips.",
            "Raise the hands on a step to make it easier.",
        ),
        ex(
            "Cable Chest Fly", CHEST, "Cable", "Intermediate",
            "Set both pulleys at shoulder height.\nStep forward with a slight lean.\nBring the handles together in front of the chest.\nReturn slowly until you feel a stretch.",
        ),
        ex(
            "Deadlift", BACK, "Barbell", "Advanced",
            "Stand with the bar over mid-foot.\nHinge and grip just outside the knees.\nBrace the torso and pull the slack out.\nStand tall by driving the hips forward.",
            "Keep the bar close to the legs. Stop if the lower back rounds.",
        ),
        ex(
            "Barbell Row", BACK, "Barbell", "Intermediate",
            "Hinge forward to about 45 degrees.\nGrip the bar shoulder width.\nPull to the lower ribs.\nLower with control.",
        ),
        ex(
            "Lat Pulldown", BACK, "Machine", "Beginner",
            "Sit with thighs under the pad.\nGrip the bar a little wider than shoulders.\nPull the bar to the upper chest.\nReturn slowly and keep the torso steady.",
        ),
        ex(
            "Seated Cable Row", BACK, "Cable", "Beginner",
            "Sit tall with knees slightly bent.\nPull the handle to the waist.\nSqueeze the shoulder blades.\nExtend the arms slowly.",
        ),
        ex(
            "Single Arm Dumbbell Row", BACK, "Dumbbell", "Beginner",
            "Support one hand on a bench.\nLet the dumbbell hang under the shoulder.\nRow toward the hip.\nLower with control and repeat.",
        ),
        ex(
            "Pull-Up", BACK, "Bodyweight", "Advanced",
            "Hang from the bar with an overhand grip.\nPull the chest toward the bar.\nLower slowly to a full hang.",
            "Use a band or an assisted machine if you cannot complete a rep.",
        ),
        ex(
            "Back Extension", BACK, "Bodyweight", "Beginner",
            "Position the hips on the pad.\nCross the arms over the chest.\nLower until you feel a stretch.\nRaise the torso until in line with the legs.",
        ),
        ex(
            "Back Squat", LEGS, "Barbell", "Intermediate",
            "Place the bar on the upper back.\nStand with feet shoulder width.\nSit down between the hips.\nDrive up through the whole foot.",
            "Keep the knees tracking over the toes.",
        ),
        ex(
            "Goblet Squat", LEGS, "Dumbbell", "Beginner",
            "Hold one dumbbell at the chest.\nSquat down between the knees.\nKeep the chest up.\nStand up and squeeze the glutes.",
        ),
        ex(
            "Leg Press", LEGS, "Machine", "Beginner",
            "Sit with the feet shoulder width on the platform.\nLower the platform until the knees reach 90 degrees.\nPush back without locking the knees.",
        ),
        ex(
            "Romanian Deadlift", LEGS, "Barbell", "Intermediate",
            "Hold the bar at the thighs.\nPush the hips back with soft knees.\nLower until you feel the hamstrings stretch.\nStand up by driving the hips forward.",
        ),
        ex(
            "Lunge", LEGS, "Bodyweight", "Beginner",
            "Step forward into a long stride.\nLower the back knee toward the floor.\nPush through the front foot to return.\nAlternate legs.",
        ),
        ex(
            "Leg Extension", LEGS, "Machine", "Beginner",
            "Sit with the pad on the shins.\nExtend the knees fully.\nPause briefly.\nLower with control.",
        ),
        ex(
            "Standing Calf Raise", LEGS, "Machine", "Beginner",
            "Stand with the balls of the feet on the platform.\nLower the heels for a stretch.\nRise onto the toes.\nPause at the top.",
        ),
        ex(
            "Bulgarian Split Squat", LEGS, "Dumbbell", "Intermediate",
            "Place the rear foot on a bench.\nLower the back knee toward the floor.\nKeep the front shin near vertical.\nPush up through the front foot.",
        ),
        ex(
            "Hip Thrust", GLUTES, "Barbell", "Intermediate",
            "Rest the upper back on a bench.\nPlace the bar over the hips.\nDrive the hips up until the body is level.\nSqueeze the glutes at the top.",
        ),
        ex(
            "Glute Bridge", GLUTES, "Bodyweight", "Beginner",
            "Lie on the back with knees bent.\nPush the hips up.\nSqueeze the glutes for two seconds.\nLower slowly.",
        ),
        ex(
            "Cable Kickback", GLUTES, "Cable", "Beginner",
            "Attach the cuff to the ankle.\nHinge slightly forward.\nKick the leg back without arching the back.\nReturn with control.",
        ),
        ex(
            "Overhead Press", SHOULDERS, "Barbell", "Intermediate",
            "Stand with the bar at the collarbone.\nBrace the abs and glutes.\nPress overhead until the arms are straight.\nLower to the collarbone.",
        ),
        ex(
            "Dumbbell Shoulder Press", SHOULDERS, "Dumbbell", "Beginner",
            "Sit or stand with dumbbells at the shoulders.\nPress up until the arms are straight.\nLower slowly.",
        ),
        ex(
            "Lateral Raise", SHOULDERS, "Dumbbell", "Beginner",
            "Hold light dumbbells at the sides.\nRaise the arms to shoulder height.\nKeep a small bend in the elbows.\nLower with control.",
        ),
        ex(
            "Rear Delt Fly", SHOULDERS, "Dumbbell", "Beginner",
            "Hinge forward with light dumbbells.\nRaise the arms out to the sides.\nSqueeze the rear shoulders.\nLower slowly.",
        ),
        ex(
            "Face Pull", SHOULDERS, "Cable", "Beginner",
            "Set the cable at face height.\nPull the rope toward the forehead.\nSpread the hands apart.\nReturn with control.",
        ),
        ex(
            "Barbell Curl", BICEPS, "Barbell", "Beginner",
            "Stand with the bar at the thighs.\nCurl to the chest without swinging.\nLower slowly to full extension.",
        ),
        ex(
            "Dumbbell Hammer Curl", BICEPS, "Dumbbell", "Beginner",
            "Hold dumbbells with a neutral grip.\nCurl up to the shoulders.\nKeep the elbows close to the body.\nLower slowly.",
        ),
        ex(
            "Cable Curl", BICEPS, "Cable", "Beginner",
            "Stand facing the pulley.\nCurl the handle to the chest.\nKeep the elbows fixed.\nReturn with control.",
        ),
        ex(
            "Triceps Pushdown", TRICEPS, "Cable", "Beginner",
            "Attach a rope at chest height.\nKeep the elbows at the sides.\nPush down until the arms are straight.\nReturn slowly.",
        ),
        ex(
            "Overhead Triceps Extension", TRICEPS, "Dumbbell", "Beginner",
            "Hold one dumbbell overhead with both hands.\nLower behind the head.\nExtend the elbows.\nKeep the upper arms still.",
        ),
        ex(
            "Close Grip Push-Up", TRICEPS, "Bodyweight", "Intermediate",
            "Place the hands under the chest, close together.\nLower with the elbows close to the body.\nPush back up.",
        ),
        ex(
            "Plank", CORE, "Bodyweight", "Beginner",
            "Rest on the forearms and toes.\nKeep the body in a straight line.\nBrace the abs and glutes.\nHold for the target time.",
        ),
        ex(
            "Dead Bug", CORE, "Bodyweight", "Beginner",
            "Lie on the back with knees over hips.\nLower one arm and the opposite leg.\nKeep the lower back pressed down.\nSwitch sides.",
        ),
        ex(
            "Hanging Leg Raise", CORE, "Bodyweight", "Advanced",
            "Hang from a bar with straight arms.\nRaise the legs to hip height.\nLower without swinging.",
        ),
        ex(
            "Cable Woodchop", CORE, "Cable", "Intermediate",
            "Set the cable high to one side.\nPull across the body and rotate the torso.\nControl the return.\nDo both sides.",
        ),
        ex(
            "Russian Twist", CORE, "Bodyweight", "Intermediate",
            "Sit with knees bent and lean back slightly.\nRotate the torso side to side.\nKeep the chest tall.",
        ),
        ex(
            "Treadmill Run", CARDIO, "Machine", "Beginner",
            "Start with a 5 minute easy walk.\nIncrease to a comfortable running pace.\nKeep the effort talkable.\nCool down with an easy walk.",
        ),
        ex(
            "Outdoor Run", CARDIO, "Bodyweight", "Intermediate",
            "Warm up with a brisk walk.\nRun at a steady easy pace.\nKeep the steps short and light.\nFinish with a walk.",
        ),
        ex(
            "Stationary Bike", CARDIO, "Machine", "Beginner",
            "Set the saddle at hip height.\nPedal at an easy pace for 5 minutes.\nIncrease resistance for the main block.\nCool down easy.",
        ),
        ex(
            "Jump Rope", CARDIO, "Bodyweight", "Intermediate",
            "Hold the handles at hip height.\nJump just high enough to clear the rope.\nLand softly on the balls of the feet.\nWork in short intervals.",
        ),
        ex(
            "Rowing Machine", CARDIO, "Machine", "Beginner",
            "Drive with the legs first.\nLean back slightly and pull to the ribs.\nReturn the arms, then the hips.\nKeep a steady rhythm.",
        ),
        ex(
            "Incline Walk", CARDIO, "Machine", "Beginner",
            "Set the incline to 5 to 10 percent.\nWalk at a brisk but controlled pace.\nDo not hold the handles.\nKeep the posture tall.",
        ),
        ex(
            "Cat Cow", MOBILITY, "Bodyweight", "Beginner",
            "Start on hands and knees.\nRound the back and tuck the chin.\nThen arch the back and lift the chest.\nMove slowly with the breath.",
        ),
        ex(
            "World's Greatest Stretch", MOBILITY, "Bodyweight", "Beginner",
            "Step into a deep lunge.\nPlace the same-side elbow inside the foot.\nRotate the other arm to the ceiling.\nHold and switch sides.",
        ),
        ex(
            "Hip Flexor Stretch", MOBILITY, "Bodyweight", "Beginner",
            "Kneel in a half kneeling position.\nTuck the pelvis and move forward slightly.\nHold for 30 seconds.\nSwitch sides.",
        ),
        ex(
            "Thoracic Rotation", MOBILITY, "Bodyweight", "Beginner",
            "Sit or kneel with the hands behind the head.\nRotate the torso to one side.\nFollow the elbow with the eyes.\nSwitch sides.",
        ),
        ex(
            "Shoulder Dislocate", MOBILITY, "Band", "Beginner",
            "Hold a band wide in front of the body.\nRaise it overhead and behind the back.\nKeep the arms straight.\nReturn slowly.",
        ),
        ex(
            "Hamstring Stretch", MOBILITY, "Bodyweight", "Beginner",
            "Sit with one leg extended.\nHinge at the hips toward the foot.\nKeep the back flat.\nHold for 30 seconds.",
        ),
        ex(
            "Calf Stretch", MOBILITY, "Bodyweight", "Beginner",
            "Place the hands on a wall.\nStep one leg back with a straight knee.\nPress the heel toward the floor.\nHold for 30 seconds.",
        ),
        ex(
            "Child's Pose", MOBILITY, "Bodyweight", "Beginner",
            "Kneel and sit back on the heels.\nReach the arms forward.\nRest the forehead on the floor.\nBreathe slowly.",
        ),
    )
}
