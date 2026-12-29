package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.TaskDao
import com.heruteguhapriyant.tasky.data.local.entity.TaskEntity
import com.heruteguhapriyant.tasky.domain.model.Priority
import com.heruteguhapriyant.tasky.domain.model.Task
import com.heruteguhapriyant.tasky.domain.model.TaskStatus
import com.heruteguhapriyant.tasky.domain.repository.TaskSortOption
import com.heruteguhapriyant.tasky.domain.repository.TaskStatusFilter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskRepositoryTest {

    private lateinit var fakeTaskDao: FakeTaskDao
    private lateinit var repository: TaskRepositoryImpl

    @Before
    fun setUp() {
        fakeTaskDao = FakeTaskDao()
        repository = TaskRepositoryImpl(fakeTaskDao)
    }

    @Test
    fun saveTask_withValidData_insertsTaskSuccessfully() = runBlocking {
        val task = Task(title = "Belajar Kotlin", categoryId = 1)
        val result = repository.saveTask(task)

        assertTrue(result.isSuccess)
        assertEquals(1, fakeTaskDao.tasks.size)
        assertEquals("Belajar Kotlin", fakeTaskDao.tasks[0].title)
    }

    @Test
    fun saveTask_editExistingTask_preservesCreatedAtAndUpdatesTitle() = runBlocking {
        val originalCreatedAt = 1_700_000_000_000L
        fakeTaskDao.tasks.add(
            TaskEntity(
                id = 7,
                title = "Old Title",
                categoryId = 1,
                createdAt = originalCreatedAt,
                updatedAt = originalCreatedAt
            )
        )

        val edited = Task(
            id = 7,
            title = "  New Title  ",
            categoryId = 2,
            createdAt = System.currentTimeMillis()
        )
        val result = repository.saveTask(edited)

        assertTrue(result.isSuccess)
        val saved = fakeTaskDao.getTaskByIdDirect(7)!!
        assertEquals("New Title", saved.title)
        assertEquals(2, saved.categoryId)
        assertEquals(originalCreatedAt, saved.createdAt)
        assertTrue(saved.updatedAt >= originalCreatedAt)
    }

    @Test
    fun saveTask_withEmptyTitle_returnsFailure() = runBlocking {
        val task = Task(title = "   ", categoryId = 1)
        val result = repository.saveTask(task)

        assertTrue(result.isFailure)
        assertEquals(0, fakeTaskDao.tasks.size)
    }

    @Test
    fun deleteTask_storesTaskInMemoryAndRemovesFromDao() = runBlocking {
        val entity = TaskEntity(id = 10, title = "Task to delete", categoryId = 1)
        fakeTaskDao.tasks.add(entity)

        val deleteResult = repository.deleteTask(10)
        assertTrue(deleteResult.isSuccess)
        assertEquals(0, fakeTaskDao.tasks.size)
        assertNotNull(repository.getRecentlyDeletedTask())
        assertEquals("Task to delete", repository.getRecentlyDeletedTask()?.title)
    }

    @Test
    fun restoreRecentlyDeletedTask_restoresTaskSuccessfully() = runBlocking {
        val entity = TaskEntity(id = 10, title = "Task to restore", categoryId = 1)
        fakeTaskDao.tasks.add(entity)

        repository.deleteTask(10)
        assertEquals(0, fakeTaskDao.tasks.size)

        val restoreResult = repository.restoreRecentlyDeletedTask()
        assertTrue(restoreResult.isSuccess)
        assertEquals(1, fakeTaskDao.tasks.size)
        assertEquals("Task to restore", fakeTaskDao.tasks[0].title)
        assertNull(repository.getRecentlyDeletedTask())
    }

    @Test
    fun toggleTaskCompleted_changesStatusFromTodoToCompletedAndBack() = runBlocking {
        val entity = TaskEntity(id = 5, title = "Task todo", categoryId = 1, status = TaskStatus.TODO)
        fakeTaskDao.tasks.add(entity)

        val result1 = repository.toggleTaskCompleted(5)
        assertTrue(result1.isSuccess)
        assertEquals(TaskStatus.COMPLETED, fakeTaskDao.tasks[0].status)
        assertNotNull(fakeTaskDao.tasks[0].completedAt)

        val result2 = repository.toggleTaskCompleted(5)
        assertTrue(result2.isSuccess)
        assertEquals(TaskStatus.TODO, fakeTaskDao.tasks[0].status)
        assertNull(fakeTaskDao.tasks[0].completedAt)
    }

    @Test
    fun getTasksByFilter_withSearchQueryCaseInsensitive_returnsMatchedTasks() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Belajar Kotlin Android", categoryId = 1))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Membeli Kopi", categoryId = 2))

        val results = repository.getTasksByFilter(
            statusFilter = TaskStatusFilter.ALL,
            searchQuery = "kotlin"
        ).first()

        assertEquals(1, results.size)
        assertEquals("Belajar Kotlin Android", results[0].title)
    }

    @Test
    fun getTasksByFilter_withPendingAndOverdueFilters_splitsWithoutOverlap() = runBlocking {
        val pastDue = System.currentTimeMillis() - (2 * 24 * 60 * 60 * 1000L)
        val futureDue = System.currentTimeMillis() + (2 * 24 * 60 * 60 * 1000L)

        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Overdue", categoryId = 1, dueDate = pastDue, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Pending Future", categoryId = 1, dueDate = futureDue, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "Pending No Due", categoryId = 1, dueDate = null))
        fakeTaskDao.tasks.add(TaskEntity(id = 4, title = "Done", categoryId = 1, status = TaskStatus.COMPLETED, dueDate = pastDue, hasDueTime = true))

        val overdue = repository.getTasksByFilter(TaskStatusFilter.OVERDUE).first()
        val pending = repository.getTasksByFilter(TaskStatusFilter.PENDING).first()
        val completed = repository.getTasksByFilter(TaskStatusFilter.COMPLETED).first()

        assertEquals(listOf("Overdue"), overdue.map { it.title })
        assertEquals(listOf("Pending Future", "Pending No Due"), pending.map { it.title })
        assertEquals(listOf("Done"), completed.map { it.title })
    }

    @Test
    fun getTasksByFilter_withCategoryFilter_returnsTasksForCategory() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Task A", categoryId = 1))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Task B", categoryId = 2))

        val results = repository.getTasksByFilter(
            statusFilter = TaskStatusFilter.ALL,
            categoryId = 2
        ).first()

        assertEquals(1, results.size)
        assertEquals("Task B", results[0].title)
    }

    @Test
    fun getTasksByFilter_withPriorityFilter_returnsMatchingPriorityOnly() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Low Task", categoryId = 1, priority = Priority.LOW))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "High Task", categoryId = 1, priority = Priority.HIGH))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "Medium Task", categoryId = 1, priority = Priority.MEDIUM))

        val highOnly = repository.getTasksByFilter(
            statusFilter = TaskStatusFilter.ALL,
            priority = Priority.HIGH
        ).first()

        assertEquals(listOf("High Task"), highOnly.map { it.title })
    }

    @Test
    fun getTasksByFilter_sortByPriorityHighFirst_ordersHighMediumLow() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Low", categoryId = 1, priority = Priority.LOW, createdAt = 300L))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Medium", categoryId = 1, priority = Priority.MEDIUM, createdAt = 200L))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "High Older", categoryId = 1, priority = Priority.HIGH, createdAt = 100L))
        fakeTaskDao.tasks.add(TaskEntity(id = 4, title = "High Newer", categoryId = 1, priority = Priority.HIGH, createdAt = 400L))

        val sorted = repository.getTasksByFilter(
            statusFilter = TaskStatusFilter.ALL,
            sortOption = TaskSortOption.PRIORITY_HIGH_FIRST
        ).first()

        assertEquals(
            listOf("High Newer", "High Older", "Medium", "Low"),
            sorted.map { it.title }
        )
    }

    @Test
    fun getTasksByFilter_sortByDeadlineSoonest_ordersSoonestFirstAndNullLast() = runBlocking {
        val base = System.currentTimeMillis() + 100_000L
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "No Deadline", categoryId = 1, dueDate = null, createdAt = 500L))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Later", categoryId = 1, dueDate = base + 50_000L, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "Soonest", categoryId = 1, dueDate = base + 10_000L, hasDueTime = true))

        val sorted = repository.getTasksByFilter(
            statusFilter = TaskStatusFilter.ALL,
            sortOption = TaskSortOption.DEADLINE_SOONEST
        ).first()

        assertEquals(
            listOf("Soonest", "Later", "No Deadline"),
            sorted.map { it.title }
        )
    }

    @Test
    fun getDashboardSummary_withAllCompleted_returnsCorrectCounts() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "T1", categoryId = 1, status = TaskStatus.COMPLETED))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "T2", categoryId = 1, status = TaskStatus.COMPLETED))

        val summary = repository.getDashboardSummary().first()

        assertEquals(2, summary.total)
        assertEquals(2, summary.completed)
        assertEquals(0, summary.pending)
        assertEquals(0, summary.overdue)
    }

    @Test
    fun getDashboardSummary_withOverdueTask_countsCorrectly() = runBlocking {
        val pastDueDate = System.currentTimeMillis() - (2 * 24 * 60 * 60 * 1000L)
        fakeTaskDao.tasks.add(
            TaskEntity(
                id = 1,
                title = "Overdue task",
                categoryId = 1,
                status = TaskStatus.TODO,
                dueDate = pastDueDate,
                hasDueTime = true
            )
        )
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Pending task", categoryId = 1, status = TaskStatus.TODO))

        val summary = repository.getDashboardSummary().first()

        assertEquals(2, summary.total)
        assertEquals(0, summary.completed)
        assertEquals(1, summary.pending)
        assertEquals(1, summary.overdue)
    }

    @Test
    fun getDashboardSummary_emptyList_returnsAllZeros() = runBlocking {
        val summary = repository.getDashboardSummary().first()

        assertEquals(0, summary.total)
        assertEquals(0, summary.completed)
        assertEquals(0, summary.pending)
        assertEquals(0, summary.overdue)
    }

    @Test
    fun getUpcomingTasks_returnsNonOverdueTasksSortedByDueDateWithLimit() = runBlocking {
        val now = System.currentTimeMillis()
        val pastDue = now - (2 * 24 * 60 * 60 * 1000L)
        val futureBase = now + (24 * 60 * 60 * 1000L)

        fakeTaskDao.tasks.add(TaskEntity(id = 0, title = "Past Overdue", categoryId = 1, dueDate = pastDue, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Task C", categoryId = 1, dueDate = futureBase + 3000, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Task A", categoryId = 1, dueDate = futureBase + 1000, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "Task B", categoryId = 1, dueDate = futureBase + 2000, hasDueTime = true))
        fakeTaskDao.tasks.add(TaskEntity(id = 4, title = "Task D", categoryId = 1, dueDate = futureBase + 4000, hasDueTime = true))
        fakeTaskDao.tasks.add(
            TaskEntity(
                id = 5,
                title = "Done",
                categoryId = 1,
                status = TaskStatus.COMPLETED,
                dueDate = futureBase + 500,
                hasDueTime = true
            )
        )

        val results = repository.getUpcomingTasks(limit = 3).first()

        assertEquals(3, results.size)
        assertEquals("Task A", results[0].title)
        assertEquals("Task B", results[1].title)
        assertEquals("Task C", results[2].title)
    }

    @Test
    fun getUpcomingTasks_excludesTasksWithoutDueDate() = runBlocking {
        val future = System.currentTimeMillis() + (24 * 60 * 60 * 1000L)
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Dengan DueDate", categoryId = 1, dueDate = future))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "Tanpa DueDate", categoryId = 1, dueDate = null))

        val results = repository.getUpcomingTasks(limit = 5).first()

        assertEquals(1, results.size)
        assertEquals("Dengan DueDate", results[0].title)
    }

    @Test
    fun getTasksByDueDateRange_returnsOnlyTasksWithinRangeSorted() = runBlocking {
        fakeTaskDao.tasks.add(TaskEntity(id = 1, title = "Before", categoryId = 1, dueDate = 900L))
        fakeTaskDao.tasks.add(TaskEntity(id = 2, title = "InRange Late", categoryId = 1, dueDate = 1800L))
        fakeTaskDao.tasks.add(TaskEntity(id = 3, title = "InRange Early", categoryId = 1, dueDate = 1200L))
        fakeTaskDao.tasks.add(TaskEntity(id = 4, title = "After", categoryId = 1, dueDate = 2500L))
        fakeTaskDao.tasks.add(TaskEntity(id = 5, title = "NoDue", categoryId = 1, dueDate = null))

        val results = repository.getTasksByDueDateRange(1000L, 2000L).first()

        assertEquals(listOf("InRange Early", "InRange Late"), results.map { it.title })
    }
}

class FakeTaskDao : TaskDao {
    val tasks = mutableListOf<TaskEntity>()
    private var idCounter = 1

    override fun getAllTasks(): Flow<List<TaskEntity>> = flowOf(tasks)

    override fun getTaskById(id: Int): Flow<TaskEntity?> = flowOf(tasks.find { it.id == id })

    override suspend fun getTaskByIdDirect(id: Int): TaskEntity? = tasks.find { it.id == id }

    override suspend fun insertTask(task: TaskEntity): Long {
        val id = if (task.id == 0) {
            val nextId = maxOf(idCounter, (tasks.maxOfOrNull { it.id } ?: 0) + 1)
            idCounter = nextId + 1
            nextId
        } else {
            if (task.id >= idCounter) idCounter = task.id + 1
            task.id
        }
        val newEntity = task.copy(id = id)
        tasks.removeAll { it.id == id }
        tasks.add(newEntity)
        return id.toLong()
    }

    override suspend fun updateTask(task: TaskEntity) {
        tasks.removeAll { it.id == task.id }
        tasks.add(task)
    }

    override suspend fun deleteTask(task: TaskEntity) {
        tasks.removeAll { it.id == task.id }
    }

    override suspend fun deleteTaskById(id: Int) {
        tasks.removeAll { it.id == id }
    }

    override suspend fun moveTasksToCategory(fromCategoryId: Int, toCategoryId: Int) {
        val updated = tasks.map {
            if (it.categoryId == fromCategoryId) it.copy(categoryId = toCategoryId) else it
        }
        tasks.clear()
        tasks.addAll(updated)
    }

    override suspend fun countTasksByCategoryId(categoryId: Int): Int {
        return tasks.count { it.categoryId == categoryId }
    }

    override fun getTasksFiltered(
        status: String?,
        categoryId: Int?,
        searchQuery: String?
    ): Flow<List<TaskEntity>> {
        return flowOf(tasks.filter { task ->
            (status == null || task.status.name == status) &&
                (categoryId == null || task.categoryId == categoryId) &&
                (searchQuery == null ||
                    task.title.contains(searchQuery, ignoreCase = true) ||
                    (task.description?.contains(searchQuery, ignoreCase = true) == true))
        })
    }

    override fun getTasksByCategoryAndSearch(
        categoryId: Int?,
        searchQuery: String?
    ): Flow<List<TaskEntity>> {
        return flowOf(tasks.filter { task ->
            (categoryId == null || task.categoryId == categoryId) &&
                (searchQuery == null ||
                    task.title.contains(searchQuery, ignoreCase = true) ||
                    (task.description?.contains(searchQuery, ignoreCase = true) == true))
        })
    }

    override fun getIncompleteTasksWithDueDate(): Flow<List<TaskEntity>> {
        return flowOf(
            tasks.filter { it.status != TaskStatus.COMPLETED && it.dueDate != null }
                .sortedBy { it.dueDate }
        )
    }

    override fun getTasksByProjectId(projectId: Int): Flow<List<TaskEntity>> {
        return flowOf(tasks.filter { it.projectId == projectId })
    }

    override fun getTasksByGoalId(goalId: Int): Flow<List<TaskEntity>> {
        return flowOf(tasks.filter { it.goalId == goalId })
    }

    override fun getTasksByDueDateRange(startMillis: Long, endMillis: Long): Flow<List<TaskEntity>> {
        return flowOf(
            tasks.filter { it.dueDate != null && it.dueDate in startMillis..endMillis }
                .sortedBy { it.dueDate }
        )
    }
}
