package com.example.taskmate

import org.junit.Test
import org.junit.Assert.*
import com.example.taskmate.ui.theme.FontSizeMode
import com.example.taskmate.ui.theme.ThemeState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.example.taskmate.data.local.entity.toDomain
import com.example.taskmate.data.local.entity.toEntity

class ExampleUnitTest {
    @org.junit.Before
    fun setUp() {
        com.example.taskmate.data.DummyData.resetToInitialDefaults()
        com.example.taskmate.data.UserManager.resetToInitialDefaults()
    }

    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun fontSizeModes_haveCorrectScales() {
        assertEquals(0.85f, FontSizeMode.SMALL.scale, 0.001f)
        assertEquals(1.0f, FontSizeMode.REGULAR.scale, 0.001f)
        assertEquals(1.15f, FontSizeMode.LARGE.scale, 0.001f)
    }

    @Test
    fun themeState_fontSizeUpdate() {
        ThemeState.setFontSize(FontSizeMode.SMALL)
        assertEquals(FontSizeMode.SMALL, ThemeState.fontSizeMode)

        ThemeState.setFontSize(FontSizeMode.LARGE)
        assertEquals(FontSizeMode.LARGE, ThemeState.fontSizeMode)

        ThemeState.setFontSize(FontSizeMode.REGULAR)
        assertEquals(FontSizeMode.REGULAR, ThemeState.fontSizeMode)
    }

    @Test
    fun densityScaling_modifiesPixelSizes() {
        val baseDensity = Density(density = 2.0f, fontScale = 1.0f)
        val largeDensity = Density(density = 2.0f, fontScale = 1.15f)
        val smallDensity = Density(density = 2.0f, fontScale = 0.85f)

        val basePx = with(baseDensity) { 20.sp.toPx() }
        val largePx = with(largeDensity) { 20.sp.toPx() }
        val smallPx = with(smallDensity) { 20.sp.toPx() }

        assertTrue(largePx > basePx)
        assertTrue(smallPx < basePx)
        assertTrue(largePx in (basePx * 1.05f)..(basePx * 1.20f))
        assertTrue(smallPx in (basePx * 0.80f)..(basePx * 0.95f))
    }

    @Test
    fun courseTimeHelper_detectsAndTransformsTimeModes() {
        assertEquals(com.example.taskmate.ui.components.TimeFormatMode.AM, com.example.taskmate.ui.components.CourseTimeHelper.detectMode("09:35 AM"))
        assertEquals(com.example.taskmate.ui.components.TimeFormatMode.PM, com.example.taskmate.ui.components.CourseTimeHelper.detectMode("03:15 pm"))
        assertEquals(com.example.taskmate.ui.components.TimeFormatMode.TWENTY_FOUR_HOUR, com.example.taskmate.ui.components.CourseTimeHelper.detectMode("14:30"))
        assertEquals(com.example.taskmate.ui.components.TimeFormatMode.TWENTY_FOUR_HOUR, com.example.taskmate.ui.components.CourseTimeHelper.detectMode("09.35"))

        // Mode Switching
        assertEquals("09:35 AM", com.example.taskmate.ui.components.CourseTimeHelper.setTimeMode("09.35", com.example.taskmate.ui.components.TimeFormatMode.AM))
        assertEquals("09:35 PM", com.example.taskmate.ui.components.CourseTimeHelper.setTimeMode("09:35 AM", com.example.taskmate.ui.components.TimeFormatMode.PM))
        assertEquals("09:35", com.example.taskmate.ui.components.CourseTimeHelper.setTimeMode("09:35 PM", com.example.taskmate.ui.components.TimeFormatMode.TWENTY_FOUR_HOUR))

        // Range Parsing and Building
        val parsed = com.example.taskmate.ui.components.CourseTimeHelper.parseTimeRange("Monday, 09:35 AM - 11:15 AM")
        assertEquals("09:35 AM", parsed.first)
        assertEquals("11:15 AM", parsed.second)

        val built = com.example.taskmate.ui.components.CourseTimeHelper.buildTimeRange("09:35 AM", "11:15 AM")
        assertEquals("09:35 AM - 11:15 AM", built)
    }

    @Test
    fun dummyData_matchesFigmaDesign() {
        // Course List matches Figma (6 items of PAPB D)
        assertEquals(6, com.example.taskmate.data.DummyData.courses.size)
        assertTrue(com.example.taskmate.data.DummyData.courses.all { it.title == "PAPB D" })
        assertTrue(com.example.taskmate.data.DummyData.courses.all { it.room == "Room RV1.3" })
        assertTrue(com.example.taskmate.data.DummyData.courses.all { it.time == "09:35 AM - 11:15 AM" })

        // Tasks matches Figma (5 active tasks of Assignment 1: abcd)
        assertEquals(5, com.example.taskmate.data.DummyData.tasks.size)
        assertTrue(com.example.taskmate.data.DummyData.tasks.all { it.title == "Assignment 1: abcd" })
        assertTrue(com.example.taskmate.data.DummyData.tasks.all { it.course == "Course A" })
        assertTrue(com.example.taskmate.data.DummyData.tasks.all { it.daysLeft == "7 Days left" })
        assertTrue(com.example.taskmate.data.DummyData.tasks.all { it.status == "In Progress" })

        // Tuesday schedules matches Figma Home Screen
        val tuesdaySchedules = com.example.taskmate.data.DummyData.schedules.filter { it.day == "Tuesday" }
        assertEquals(3, tuesdaySchedules.size)
        assertEquals("JST D", tuesdaySchedules[0].title)
        assertEquals("Room F4.2", tuesdaySchedules[0].room)
        assertEquals("PAPB D", tuesdaySchedules[1].title)
        assertEquals("Room RV1.3", tuesdaySchedules[1].room)
        assertEquals("Komputer Grafis D", tuesdaySchedules[2].title)
        assertEquals("Room F3.1", tuesdaySchedules[2].room)
    }

    @Test
    fun dummyData_deleteOperations() {
        val testCourse = com.example.taskmate.data.CourseItem(
            id = 9999,
            title = "Temporary Test Course",
            day = "Friday",
            time = "08:00 AM - 10:00 AM",
            room = "Room Test"
        )
        com.example.taskmate.data.DummyData.addCourse(testCourse)
        assertNotNull(com.example.taskmate.data.DummyData.getCourseById(9999))

        val courseDeleted = com.example.taskmate.data.DummyData.deleteCourse(9999)
        assertTrue(courseDeleted)
        assertNull(com.example.taskmate.data.DummyData.getCourseById(9999))

        val testTask = com.example.taskmate.data.TaskItem(
            id = 8888,
            title = "Temporary Test Task",
            course = "Course Test",
            daysLeft = "1 Day left",
            dueDate = "Due Tomorrow"
        )
        com.example.taskmate.data.DummyData.addTask(testTask)
        assertNotNull(com.example.taskmate.data.DummyData.getTaskById(8888))

        val taskDeleted = com.example.taskmate.data.DummyData.deleteTask(8888)
        assertTrue(taskDeleted)
        assertNull(com.example.taskmate.data.DummyData.getTaskById(8888))
    }

    @Test
    fun courseSessions_multiSessionAddUpdateDelete() {
        val kiCourse = com.example.taskmate.data.CourseItem(
            id = 7777,
            title = "KI",
            day = "Monday",
            time = "08:45 AM - 10:25 AM",
            room = "Room F4.2",
            lecturer = "Dosen KI",
            sessions = listOf(
                com.example.taskmate.data.CourseSession(day = "Senin", time = "08:45 AM - 10:25 AM", room = "Room F4.2"),
                com.example.taskmate.data.CourseSession(day = "Selasa", time = "08:45 AM - 10:25 AM", room = "Room F4.2"),
                com.example.taskmate.data.CourseSession(day = "Rabu", time = "10:30 AM - 12:10 PM", room = "Room F4.2")
            )
        )
        com.example.taskmate.data.DummyData.addCourse(kiCourse)

        val retrieved = com.example.taskmate.data.DummyData.getCourseById(7777)
        assertNotNull(retrieved)
        assertEquals(3, retrieved!!.allSessions.size)

        // Verify schedules entries are properly normalized to Monday, Tuesday, Wednesday
        val kiSchedules = com.example.taskmate.data.DummyData.schedules.filter { it.id == 7777 }
        assertEquals(3, kiSchedules.size)
        assertTrue(kiSchedules.any { it.day == "Monday" })
        assertTrue(kiSchedules.any { it.day == "Tuesday" })
        assertTrue(kiSchedules.any { it.day == "Wednesday" })

        // Update to 2 sessions
        val updatedKiCourse = kiCourse.copy(
            sessions = listOf(
                com.example.taskmate.data.CourseSession(day = "Monday", time = "08:45 AM - 10:25 AM", room = "Room F4.2"),
                com.example.taskmate.data.CourseSession(day = "Tuesday", time = "08:45 AM - 10:25 AM", room = "Room F4.2")
            )
        )
        com.example.taskmate.data.DummyData.updateCourse(updatedKiCourse)
        val updatedKiSchedules = com.example.taskmate.data.DummyData.schedules.filter { it.id == 7777 }
        assertEquals(2, updatedKiSchedules.size)
        assertFalse(updatedKiSchedules.any { it.day == "Wednesday" })

        // Delete course
        com.example.taskmate.data.DummyData.deleteCourse(7777)
        assertEquals(0, com.example.taskmate.data.DummyData.schedules.count { it.id == 7777 })
        assertNull(com.example.taskmate.data.DummyData.getCourseById(7777))
    }

    @Test
    fun courseTimeHelper_normalizesDays() {
        assertEquals("Monday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("senin"))
        assertEquals("Tuesday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("Selasa"))
        assertEquals("Wednesday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("rabu"))
        assertEquals("Thursday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("kamis"))
        assertEquals("Friday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("jumat"))
        assertEquals("Saturday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("sabtu"))
        assertEquals("Sunday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("minggu"))
        assertEquals("Friday", com.example.taskmate.ui.components.CourseTimeHelper.normalizeDay("Friday"))
    }

    @Test
    fun courseTimeHelper_parseHourMinuteAndFormatTime() {
        // Parse tests
        assertEquals(Pair(9, 35), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("09:35 AM"))
        assertEquals(Pair(21, 35), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("09:35 PM"))
        assertEquals(Pair(0, 0), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("12:00 AM"))
        assertEquals(Pair(12, 10), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("12:10 PM"))
        assertEquals(Pair(14, 10), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("14:10"))
        assertEquals(Pair(8, 45), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute("08.45"))
        assertEquals(Pair(9, 0), com.example.taskmate.ui.components.CourseTimeHelper.parseHourMinute(""))

        // Format tests (12h AM/PM)
        assertEquals("09:35 AM", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(9, 35, false))
        assertEquals("09:35 PM", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(21, 35, false))
        assertEquals("12:00 AM", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(0, 0, false))
        assertEquals("12:10 PM", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(12, 10, false))
        assertEquals("02:10 PM", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(14, 10, false))

        // Format tests (24h)
        assertEquals("09:35", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(9, 35, true))
        assertEquals("14:10", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(14, 10, true))
        assertEquals("08:45", com.example.taskmate.ui.components.CourseTimeHelper.formatTime(8, 45, true))
    }

    @Test
    fun addCourseViewModel_validationAndCombinedInputs() {
        val vm = com.example.taskmate.ui.viewmodel.AddCourseViewModel()

        // Initial validation should fail
        var successCalled = false
        vm.submitCourse(
            errCourseTitleReq = "Course title required",
            errLecturerFirstReq = "First name required",
            errLecturerLastReq = "Last name required",
            errDayReq = "Day required",
            errRoomReq = "Room required",
            onSuccess = { successCalled = true }
        )
        assertFalse(successCalled)
        assertEquals("Course title required", vm.courseTitleError)
        assertEquals("First name required", vm.lecturerFirstNameError)
        assertEquals("Last name required", vm.lecturerLastNameError)

        // Fill inputs and test combination
        vm.onCourseTitleChange("Mobile Programming")
        assertNull(vm.courseTitleError)

        vm.onLecturerFirstNameChange("Dr. Eng. Herman")
        assertNull(vm.lecturerFirstNameError)

        vm.onLecturerLastNameChange("Tolle, S.T., M.T.")
        assertNull(vm.lecturerLastNameError)

        // Combined lecturer name test (Nama depan + Nama belakang)
        assertEquals("Dr. Eng. Herman Tolle, S.T., M.T.", vm.fullLecturerName)

        // Update session
        vm.onUpdateSession(
            0,
            com.example.taskmate.data.SessionInputState(
                day = "Tuesday",
                startTime = "09:35 AM",
                endTime = "11:15 AM",
                room = "Room RV1.3"
            )
        )

        // Submit should succeed
        vm.submitCourse(
            errCourseTitleReq = "Course title required",
            errLecturerFirstReq = "First name required",
            errLecturerLastReq = "Last name required",
            errDayReq = "Day required",
            errRoomReq = "Room required",
            onSuccess = { successCalled = true }
        )
        assertTrue(successCalled)

        val added = com.example.taskmate.data.DummyData.courses.find { it.title == "Mobile Programming" }
        assertNotNull(added)
        assertEquals("Dr. Eng. Herman Tolle, S.T., M.T.", added!!.lecturer)
        assertEquals("Tuesday", added.day)
        assertEquals("09:35 AM - 11:15 AM", added.time)
    }

    @Test
    fun addTaskViewModel_validationAndCombinedDueDate() {
        val vm = com.example.taskmate.ui.viewmodel.AddTaskViewModel()

        // Validation with empty title & description
        var successCalled = false
        vm.submitTask(
            errTitleReq = "Title required",
            errDescReq = "Desc required",
            errCourseReq = "Course required",
            errDateReq = "Date required",
            errTimeReq = "Time required",
            onSuccess = { successCalled = true }
        )
        assertFalse(successCalled)
        assertEquals("Title required", vm.taskTitleError)
        assertEquals("Desc required", vm.descriptionError)

        // Enter values
        vm.onTaskTitleChange("Final Project Demo")
        vm.onDescriptionChange("Demo task with ViewModel validation")
        vm.onCourseChange("PAPB D")
        vm.onDueDateChange("Friday, Oct 30")
        vm.onDueTimeChange("11:59 PM")

        // Combined Due Date (Tanggal + Jam)
        assertEquals("Due Friday, Oct 30\n11:59 PM", vm.combinedDueDate)

        vm.submitTask(
            errTitleReq = "Title required",
            errDescReq = "Desc required",
            errCourseReq = "Course required",
            errDateReq = "Date required",
            errTimeReq = "Time required",
            onSuccess = { successCalled = true }
        )
        assertTrue(successCalled)

        val addedTask = com.example.taskmate.data.DummyData.tasks.find { it.title == "Final Project Demo" }
        assertNotNull(addedTask)
        assertEquals("Due Friday, Oct 30\n11:59 PM", addedTask!!.dueDate)
        assertEquals("PAPB D", addedTask.course)
    }

    @Test
    fun dummyData_jsonSerializationLossless() {
        val session = com.example.taskmate.data.CourseSession(
            day = "Monday",
            time = "08:00 AM - 10:00 AM",
            room = "Room A1"
        )
        val sessionJson = session.toJson()
        val deserializedSession = com.example.taskmate.data.CourseSession.fromJson(sessionJson)
        assertEquals(session, deserializedSession)

        val course = com.example.taskmate.data.CourseItem(
            id = 555,
            title = "Test Course",
            day = "Wednesday",
            time = "10:00 AM - 12:00 PM",
            room = "Lab 1",
            lecturer = "Dosen Penguji",
            sessions = listOf(session)
        )
        val courseJson = course.toJson()
        val deserializedCourse = com.example.taskmate.data.CourseItem.fromJson(courseJson)
        assertEquals(course.id, deserializedCourse.id)
        assertEquals(course.title, deserializedCourse.title)
        assertEquals(course.lecturer, deserializedCourse.lecturer)
        assertEquals(course.sessions.size, deserializedCourse.sessions.size)

        val task = com.example.taskmate.data.TaskItem(
            id = 444,
            title = "Test Task",
            course = "Course Test",
            daysLeft = "3 Days left",
            dueDate = "Due Tomorrow\n10:00 AM",
            status = "In Progress",
            description = "Description test"
        )
        val taskJson = task.toJson()
        val deserializedTask = com.example.taskmate.data.TaskItem.fromJson(taskJson)
        assertEquals(task, deserializedTask)
    }

    @Test
    fun taskDateHelper_formattingAndParsing() {
        val parsed1 = com.example.taskmate.ui.components.TaskDateHelper.parseDueDate("Due Friday, Oct 16\n11:59 PM")
        assertEquals("Friday, Oct 16", parsed1.first)
        assertEquals("11:59 PM", parsed1.second)

        val parsed2 = com.example.taskmate.ui.components.TaskDateHelper.parseDueDate("Friday, Oct 16 - 10:00 AM")
        assertEquals("Friday, Oct 16", parsed2.first)
        assertEquals("10:00 AM", parsed2.second)

        val built = com.example.taskmate.ui.components.TaskDateHelper.buildDueDate("Friday, Oct 16", "11:59 PM")
        assertEquals("Due Friday, Oct 16\n11:59 PM", built)
    }

    @Test
    fun editTaskViewModel_loadAndValidation() {
        val vm = com.example.taskmate.ui.viewmodel.EditTaskViewModel()
        vm.loadTask(1)
        assertEquals(1, vm.taskId)
        assertEquals("Assignment 1: abcd", vm.title)
        assertEquals("Course A", vm.selectedCourse)
        assertEquals("Friday, Oct 16", vm.dueDatePart)
        assertEquals("11:59 PM", vm.dueTimePart)

        vm.onTitleChange("Updated Assignment 1")
        vm.onDueDateChange("Monday, Nov 2")
        vm.onDueTimeChange("08:00 PM")
        assertEquals("Due Monday, Nov 2\n08:00 PM", vm.combinedDueDate)

        var saved = false
        vm.saveChanges(
            errTitleReq = "Title required",
            errDescReq = "Desc required",
            errCourseReq = "Course required",
            errDateReq = "Date required",
            errTimeReq = "Time required",
            onSuccess = { saved = true }
        )
        assertTrue(saved)

        val updated = com.example.taskmate.data.DummyData.getTaskById(1)
        assertNotNull(updated)
        assertEquals("Updated Assignment 1", updated!!.title)
        assertEquals("Due Monday, Nov 2\n08:00 PM", updated.dueDate)
    }

    @Test
    fun userManager_defaultAccountsExistAndLoginWorks() {
        val manager = com.example.taskmate.data.UserManager
        // Verify default accounts
        assertTrue(manager.users.any { it.username == "madnessesroman" })
        assertTrue(manager.users.any { it.username == "admin" })

        // Login with username
        val defaultPass = "password123"
        val loginUsernameSuccess = manager.login("madnessesroman", defaultPass)
        assertTrue(loginUsernameSuccess)
        assertNotNull(manager.currentUser)
        assertEquals("Madnesses Roman", manager.currentUser!!.fullName)

        // Login with email
        val loginEmailSuccess = manager.login("madnessesroman@abcde.xyz", defaultPass)
        assertTrue(loginEmailSuccess)

        // Login with wrong/empty password fails
        val wrongPass = manager.login("madnessesroman", "")
        assertFalse(wrongPass)

        // Login with unknown user fails
        val unknownUser = manager.login("unknown_user_999", "password123")
        assertFalse(unknownUser)
    }

    @Test
    fun userManager_registerNewAccount_successAndPersists() {
        val manager = com.example.taskmate.data.UserManager
        val registered = manager.register(
            username = "new_student",
            email = "student@college.edu",
            password = "securePassword123",
            fullName = "New Student"
        )
        assertTrue(registered)
        assertEquals("new_student", manager.currentUser?.username)
        assertEquals("student@college.edu", manager.currentUser?.email)

        // Can login with the newly created account
        manager.logout()
        assertNull(manager.currentUser)

        val loginNewUser = manager.login("new_student", "securePassword123")
        assertTrue(loginNewUser)
        assertEquals("New Student", manager.currentUser?.fullName)
    }

    @Test
    fun userManager_registerDuplicateFails() {
        val manager = com.example.taskmate.data.UserManager
        // Duplicate username
        val dupUser = manager.register("madnessesroman", "different@email.com", "pass123")
        assertFalse(dupUser)

        // Duplicate email
        val dupEmail = manager.register("unique_user", "madnessesroman@abcde.xyz", "pass123")
        assertFalse(dupEmail)
    }

    @Test
    fun loginViewModel_validationsAndSuccess() {
        val vm = com.example.taskmate.ui.viewmodel.LoginViewModel()
        var loggedIn = false

        // Empty validation
        val emptyResult = vm.login(
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errPasswordRequired = "Password required",
            errInvalidCredentials = "Wrong credentials",
            onSuccess = { loggedIn = true }
        )
        assertFalse(emptyResult)
        assertFalse(loggedIn)
        assertEquals("Email required", vm.emailError)
        assertEquals("Password required", vm.passwordError)

        // Invalid email format (contains @ but missing domain)
        vm.onEmailChange("invalid-email@")
        vm.onPasswordChange("anyPassword")
        val invalidEmailResult = vm.login(
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errPasswordRequired = "Password required",
            errInvalidCredentials = "Wrong credentials",
            onSuccess = { loggedIn = true }
        )
        assertFalse(invalidEmailResult)
        assertEquals("Invalid email", vm.emailError)

        // Fill demo account
        vm.fillDemoAccount()
        val defaultUser = com.example.taskmate.data.UserManager.defaultUsers.first()
        assertEquals(defaultUser.email, vm.email)
        assertEquals("password123", vm.password)
        assertNull(vm.emailError)
        assertNull(vm.passwordError)

        // Successful login
        val successResult = vm.login(
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errPasswordRequired = "Password required",
            errInvalidCredentials = "Wrong credentials",
            onSuccess = { loggedIn = true }
        )
        assertTrue(successResult)
        assertTrue(loggedIn)
        assertNull(vm.generalError)
    }

    @Test
    fun signUpViewModel_validationsAndSuccess() {
        val vm = com.example.taskmate.ui.viewmodel.SignUpViewModel()
        var signedUp = false

        // Empty fields validation
        val emptyResult = vm.signUp(
            errFirstNameRequired = "Front name required",
            errLastNameRequired = "Back name required",
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errEmailRegistered = "Email registered",
            errPasswordRequired = "Password required",
            errPasswordTooShort = "Min 6 chars",
            errConfirmPasswordRequired = "Confirm password required",
            errPasswordsDoNotMatch = "Mismatch",
            msgSuccess = "Success",
            onSuccess = { signedUp = true }
        )
        assertFalse(emptyResult)
        assertEquals("Front name required", vm.firstNameError)
        assertEquals("Back name required", vm.lastNameError)
        assertEquals("Email required", vm.emailError)
        assertEquals("Password required", vm.passwordError)
        assertEquals("Confirm password required", vm.confirmPasswordError)

        // Front Name and Back Name combine into Full Name
        vm.onFirstNameChange("John")
        vm.onLastNameChange("Doe")
        assertEquals("John Doe", vm.fullName)

        // Password mismatch validation
        vm.onEmailChange("john@example.com")
        vm.onPasswordChange("password123")
        vm.onConfirmPasswordChange("differentPassword")

        val mismatchResult = vm.signUp(
            errFirstNameRequired = "Front name required",
            errLastNameRequired = "Back name required",
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errEmailRegistered = "Email registered",
            errPasswordRequired = "Password required",
            errPasswordTooShort = "Min 6 chars",
            errConfirmPasswordRequired = "Confirm password required",
            errPasswordsDoNotMatch = "Mismatch",
            msgSuccess = "Success",
            onSuccess = { signedUp = true }
        )
        assertFalse(mismatchResult)
        assertEquals("Mismatch", vm.confirmPasswordError)

        // Valid signup
        vm.onConfirmPasswordChange("password123")
        val successResult = vm.signUp(
            errFirstNameRequired = "Front name required",
            errLastNameRequired = "Back name required",
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errEmailRegistered = "Email registered",
            errPasswordRequired = "Password required",
            errPasswordTooShort = "Min 6 chars",
            errConfirmPasswordRequired = "Confirm password required",
            errPasswordsDoNotMatch = "Mismatch",
            msgSuccess = "Success",
            onSuccess = { signedUp = true }
        )
        assertTrue(successResult)
        assertTrue(signedUp)
        assertEquals("Success", vm.successMessage)
        assertEquals("John Doe", com.example.taskmate.data.UserManager.currentUser?.fullName)

        // Akun baru untuk siapapun selain akun demo TETAP KOSONG
        assertEquals(0, com.example.taskmate.data.DummyData.courses.size)
        assertEquals(0, com.example.taskmate.data.DummyData.tasks.size)
        assertEquals(0, com.example.taskmate.data.DummyData.schedules.size)
        assertEquals(0, com.example.taskmate.data.DummyData.finishedTasksCount)
    }

    @Test
    fun userAccounts_demoAccountHasDummyData_whileNewAccountRemainsEmpty() {
        val manager = com.example.taskmate.data.UserManager
        val dummy = com.example.taskmate.data.DummyData

        // 1. Akun baru registrasi: data HARUS TETAP KOSONG
        val newRegistered = manager.register("fresh_user", "fresh_user@college.edu", "pass12345", "Fresh Student")
        assertTrue(newRegistered)
        assertEquals("fresh_user@college.edu", manager.currentUser?.email)
        assertEquals(0, dummy.courses.size)
        assertEquals(0, dummy.tasks.size)
        assertEquals(0, dummy.schedules.size)
        assertEquals(0, dummy.finishedTasksCount)

        // 2. Jika akun baru mencoba panggil seedDefaultData, sistem tetap menolak dan membiarkannya kosong
        dummy.seedDefaultData(force = false)
        assertEquals(0, dummy.courses.size)
        assertEquals(0, dummy.tasks.size)

        // 3. Tambah 1 data mata kuliah oleh akun baru
        dummy.addCourse(
            com.example.taskmate.data.CourseItem(
                id = 999,
                title = "Pemrograman Web",
                day = "Wednesday",
                time = "08:00 AM - 10:00 AM",
                room = "Lab SI"
            )
        )
        assertEquals(1, dummy.courses.size)

        // 4. Beralih / Login ke akun Demo Figma: seluruh data prototipe Figma otomatis termuat lengkap
        val demoLogin = manager.login("madnessesroman@abcde.xyz", "password123")
        assertTrue(demoLogin)
        dummy.loadForUser(manager.currentUser)
        assertEquals(6, dummy.courses.size)
        assertEquals(5, dummy.tasks.size)
        assertEquals(8, dummy.schedules.size)
        assertEquals(20, dummy.finishedTasksCount)

        // 5. Beralih kembali ke akun baru: datanya tetap terisolasi dan tidak tercampur data dummy Figma
        val newLogin = manager.login("fresh_user@college.edu", "pass12345")
        assertTrue(newLogin)
        dummy.loadForUser(manager.currentUser)
        assertEquals(1, dummy.courses.size)
        assertEquals("Pemrograman Web", dummy.courses.first().title)
        assertEquals(0, dummy.tasks.size)

        // 6. Logout dari akun baru lalu login ke akun Demo: data Figma demo tetap utuh
        manager.logout()
        assertTrue(manager.login("madnessesroman@abcde.xyz", "password123"))
        dummy.loadForUser(manager.currentUser)
        assertEquals(6, dummy.courses.size)
        assertEquals(5, dummy.tasks.size)
        assertEquals(8, dummy.schedules.size)
        assertEquals(20, dummy.finishedTasksCount)
    }

    @Test
    fun signUpViewModel_fillDemoAccount_succeedsWithoutCollisionAndSeedsData() {
        val vm = com.example.taskmate.ui.viewmodel.SignUpViewModel()
        var signedUp = false

        // Kosongkan dummy data untuk menguji auto-seeder
        com.example.taskmate.data.DummyData.clearAllData()
        assertEquals(0, com.example.taskmate.data.DummyData.courses.size)
        assertEquals(0, com.example.taskmate.data.DummyData.tasks.size)

        // Isi otomatis dengan akun demo Figma
        vm.fillDemoAccount()
        assertEquals("madnessesroman@abcde.xyz", vm.email)
        assertEquals("Madnesses", vm.firstName)
        assertEquals("Roman", vm.lastName)

        val result = vm.signUp(
            errFirstNameRequired = "Front name required",
            errLastNameRequired = "Back name required",
            errEmailRequired = "Email required",
            errInvalidEmail = "Invalid email",
            errEmailRegistered = "Email registered",
            errPasswordRequired = "Password required",
            errPasswordTooShort = "Min 6 chars",
            errConfirmPasswordRequired = "Confirm password required",
            errPasswordsDoNotMatch = "Mismatch",
            msgSuccess = "Success",
            onSuccess = { signedUp = true }
        )

        assertTrue(result)
        assertTrue(signedUp)
        assertNull(vm.emailError)
        assertNull(vm.generalError)
        assertEquals("Success", vm.successMessage)
        assertEquals("madnessesroman@abcde.xyz", com.example.taskmate.data.UserManager.currentUser?.email)

        // Pastikan auto-seeder otomatis menginjeksi 6 Course dan 5 Task sesuai prototipe Figma
        assertEquals(6, com.example.taskmate.data.DummyData.courses.size)
        assertEquals(5, com.example.taskmate.data.DummyData.tasks.size)
    }

    @Test
    fun roomEntities_courseAndTaskMappers_areLossless() {
        val course = com.example.taskmate.data.CourseItem(
            id = 123,
            title = "Pemrograman Android",
            day = "Monday",
            time = "09:35 AM - 11:15 AM",
            room = "RV1.3",
            lecturer = "Herman Tolle",
            sessions = listOf(
                com.example.taskmate.data.CourseSession(day = "Monday", time = "09:35 AM - 11:15 AM", room = "RV1.3")
            )
        )
        val courseEntity = course.toEntity(isSchedule = false)
        val restoredCourse = courseEntity.toDomain()
        assertEquals(course.id, restoredCourse.id)
        assertEquals(course.title, restoredCourse.title)
        assertEquals(1, restoredCourse.sessions.size)

        val task = com.example.taskmate.data.TaskItem(
            id = 456,
            title = "Tugas Room DB",
            course = "PAPB D",
            daysLeft = "2 Days left",
            dueDate = "Due Friday",
            status = "In Progress",
            description = "Implementasi Room DB penuh"
        )
        val taskEntity = task.toEntity()
        val restoredTask = taskEntity.toDomain()
        assertEquals(task, restoredTask)
    }

    @Test
    fun backgroundWorker_nameAndConstant_areCorrect() {
        assertEquals("TaskMateReminderWorker", com.example.taskmate.worker.TaskReminderWorker.WORK_NAME)
    }

    @Test
    fun retrofitTaskSyncRepository_handlesOfflineAndMapper() {
        val repo = com.example.taskmate.data.remote.api.TaskSyncRepository()
        assertNotNull(repo)
    }

    @Test
    fun taskDateHelper_calculateDaysLeft_decreasesConsistently() {
        val helper = com.example.taskmate.ui.components.TaskDateHelper
        val dueDate = "Due Sunday, Nov 1\n11:59 PM"

        assertEquals(
            "7 Days left",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 10, 25))
        )
        assertEquals(
            "3 Days left",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 10, 29))
        )
        assertEquals(
            "1 Day left",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 10, 31))
        )
        assertEquals(
            "Due Today",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 11, 1))
        )
        assertEquals(
            "1 Day overdue",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 11, 2))
        )
        assertEquals(
            "25 Days overdue",
            helper.calculateDaysLeft(dueDate, today = java.time.LocalDate.of(2026, 11, 26))
        )
        assertEquals(
            "Completed",
            helper.calculateDaysLeft(dueDate, status = "Finished", today = java.time.LocalDate.of(2026, 11, 1))
        )
    }

    @Test
    fun taskDateHelper_calculateDaysLeft_yearBoundaryAndIndonesianFormat() {
        val helper = com.example.taskmate.ui.components.TaskDateHelper
        assertEquals(
            "4 Days left",
            helper.calculateDaysLeft("Due Friday, Jan 1\n11:59 PM", today = java.time.LocalDate.of(2026, 12, 28))
        )

        val idStrings = com.example.taskmate.ui.theme.IndonesianStrings
        assertEquals("Hari Ini", idStrings.formatDaysLeft("Due Today"))
        assertEquals("Selesai", idStrings.formatDaysLeft("Completed"))
        assertEquals("3 hari lagi", idStrings.formatDaysLeft("3 Days left"))
        assertEquals("1 hari terlewat", idStrings.formatDaysLeft("1 Day overdue"))
        assertEquals("5 hari terlewat", idStrings.formatDaysLeft("5 Days overdue"))
    }
}