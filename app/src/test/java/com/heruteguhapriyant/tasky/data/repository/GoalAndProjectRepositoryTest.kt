package com.heruteguhapriyant.tasky.data.repository

import com.heruteguhapriyant.tasky.data.local.dao.GoalDao
import com.heruteguhapriyant.tasky.data.local.dao.GoalWithProgressTuple
import com.heruteguhapriyant.tasky.data.local.dao.ProjectDao
import com.heruteguhapriyant.tasky.data.local.dao.ProjectWithProgressTuple
import com.heruteguhapriyant.tasky.data.local.entity.GoalEntity
import com.heruteguhapriyant.tasky.data.local.entity.ProjectEntity
import com.heruteguhapriyant.tasky.domain.model.Goal
import com.heruteguhapriyant.tasky.domain.model.GoalWithProgress
import com.heruteguhapriyant.tasky.domain.model.Project
import com.heruteguhapriyant.tasky.domain.model.ProjectWithProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalAndProjectRepositoryTest {

    @Test
    fun goalRepository_saveEditAndDelete_preservesCreatedAtAndValidatesTitle() = runBlocking {
        val dao = FakeGoalDao()
        val repo = GoalRepositoryImpl(dao)

        assertTrue(repo.saveGoal(Goal(title = "   ")).isFailure)

        val id = repo.saveGoal(Goal(title = "  Belajar Kotlin  ", description = "Target V2")).getOrThrow().toInt()
        val created = dao.getGoalByIdDirect(id)!!
        assertEquals("Belajar Kotlin", created.title)

        val editResult = repo.saveGoal(Goal(id = id, title = "Belajar Kotlin Lanjut", createdAt = 0L))
        assertTrue(editResult.isSuccess)
        val edited = dao.getGoalByIdDirect(id)!!
        assertEquals("Belajar Kotlin Lanjut", edited.title)
        assertEquals(created.createdAt, edited.createdAt)

        assertTrue(repo.deleteGoal(id).isSuccess)
        assertEquals(0, dao.items.size)
    }

    @Test
    fun projectRepository_saveEditAndFilterByGoal_worksCleanly() = runBlocking {
        val dao = FakeProjectDao()
        val repo = ProjectRepositoryImpl(dao)

        assertTrue(repo.saveProject(Project(name = "")).isFailure)

        val id = repo.saveProject(Project(name = "Membuat To-Do App", goalId = 1)).getOrThrow().toInt()
        val byGoal = repo.getProjectsByGoalId(1).first()
        assertEquals(1, byGoal.size)
        assertEquals("Membuat To-Do App", byGoal[0].name)

        assertTrue(repo.deleteProject(id).isSuccess)
        assertEquals(0, dao.items.size)
    }

    @Test
    fun progressCalculations_computeAccuratePercentages() {
        val goalProgress = GoalWithProgress(goal = Goal(id = 1, title = "G1"), totalTasks = 5, completedTasks = 3)
        assertEquals(60, goalProgress.progressPercent)

        val emptyGoal = GoalWithProgress(goal = Goal(id = 2, title = "G2"), totalTasks = 0, completedTasks = 0)
        assertEquals(0, emptyGoal.progressPercent)

        val projectProgress = ProjectWithProgress(project = Project(id = 1, name = "P1"), totalTasks = 5, completedTasks = 2)
        assertEquals(40, projectProgress.progressPercent)
    }
}

private class FakeGoalDao : GoalDao {
    val items = mutableListOf<GoalEntity>()
    private var nextId = 1

    override fun getAllGoals(): Flow<List<GoalEntity>> = flowOf(items)
    override fun getGoalById(id: Int): Flow<GoalEntity?> = flowOf(items.find { it.id == id })
    override suspend fun getGoalByIdDirect(id: Int): GoalEntity? = items.find { it.id == id }
    override fun getGoalsWithProgress(): Flow<List<GoalWithProgressTuple>> = flowOf(
        items.map {
            GoalWithProgressTuple(it.id, it.title, it.description, it.targetDate, it.status, it.createdAt, it.updatedAt, 0, 0)
        }
    )

    override suspend fun insertGoal(goal: GoalEntity): Long {
        val id = if (goal.id == 0) nextId++ else goal.id
        items.removeAll { it.id == id }
        items.add(goal.copy(id = id))
        return id.toLong()
    }

    override suspend fun updateGoal(goal: GoalEntity) {
        items.removeAll { it.id == goal.id }
        items.add(goal)
    }

    override suspend fun deleteGoal(goal: GoalEntity) {
        items.removeAll { it.id == goal.id }
    }

    override suspend fun deleteGoalById(id: Int) {
        items.removeAll { it.id == id }
    }
}

private class FakeProjectDao : ProjectDao {
    val items = mutableListOf<ProjectEntity>()
    private var nextId = 1

    override fun getAllProjects(): Flow<List<ProjectEntity>> = flowOf(items)
    override fun getProjectsByGoalId(goalId: Int): Flow<List<ProjectEntity>> =
        flowOf(items.filter { it.goalId == goalId })

    override fun getProjectById(id: Int): Flow<ProjectEntity?> = flowOf(items.find { it.id == id })
    override suspend fun getProjectByIdDirect(id: Int): ProjectEntity? = items.find { it.id == id }
    override fun getProjectsWithProgress(): Flow<List<ProjectWithProgressTuple>> = flowOf(
        items.map {
            ProjectWithProgressTuple(it.id, it.name, it.description, it.goalId, it.status, it.createdAt, it.updatedAt, 0, 0)
        }
    )

    override suspend fun insertProject(project: ProjectEntity): Long {
        val id = if (project.id == 0) nextId++ else project.id
        items.removeAll { it.id == id }
        items.add(project.copy(id = id))
        return id.toLong()
    }

    override suspend fun updateProject(project: ProjectEntity) {
        items.removeAll { it.id == project.id }
        items.add(project)
    }

    override suspend fun deleteProject(project: ProjectEntity) {
        items.removeAll { it.id == project.id }
    }

    override suspend fun deleteProjectById(id: Int) {
        items.removeAll { it.id == id }
    }
}

