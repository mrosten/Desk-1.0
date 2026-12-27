package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    // Window groups
    @Query("SELECT * FROM window_groups ORDER BY sortOrder ASC")
    fun observeGroups(): Flow<List<WindowGroupEntity>>

    @Query("SELECT * FROM window_groups ORDER BY sortOrder ASC")
    suspend fun getGroupsOnce(): List<WindowGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroup(group: WindowGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGroups(groups: List<WindowGroupEntity>)

    @Update
    suspend fun updateGroup(group: WindowGroupEntity)

    @Query("DELETE FROM window_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: String)

    @Query("DELETE FROM window_groups")
    suspend fun clearGroups()

    // App assignments
    @Query("SELECT * FROM app_assignments ORDER BY sortOrder ASC")
    fun observeAssignments(): Flow<List<AppAssignmentEntity>>

    @Query("SELECT * FROM app_assignments")
    suspend fun getAssignmentsOnce(): List<AppAssignmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignment(assignment: AppAssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssignments(assignments: List<AppAssignmentEntity>)

    @Query("UPDATE app_assignments SET groupId = :targetGroupId WHERE groupId = :sourceGroupId")
    suspend fun reassignGroupApps(sourceGroupId: String, targetGroupId: String)

    @Query("UPDATE app_assignments SET isNewBadge = 0 WHERE componentKey = :componentKey")
    suspend fun clearNewBadge(componentKey: String)

    @Query("DELETE FROM app_assignments WHERE componentKey = :componentKey")
    suspend fun deleteAssignment(componentKey: String)

    @Query("DELETE FROM app_assignments")
    suspend fun clearAssignments()

    // Workspaces
    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC")
    fun observeWorkspaces(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC")
    suspend fun getWorkspacesOnce(): List<WorkspaceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspace(workspace: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspaces(workspaces: List<WorkspaceEntity>)

    @Update
    suspend fun updateWorkspace(workspace: WorkspaceEntity)

    @Query("DELETE FROM workspaces WHERE id = :workspaceId")
    suspend fun deleteWorkspaceById(workspaceId: String)

    @Query("DELETE FROM workspaces")
    suspend fun clearWorkspaces()

    // Preferences
    @Query("SELECT * FROM launcher_prefs WHERE id = 1")
    fun observePrefs(): Flow<LauncherPrefsEntity?>

    @Query("SELECT * FROM launcher_prefs WHERE id = 1")
    suspend fun getPrefsOnce(): LauncherPrefsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrefs(prefs: LauncherPrefsEntity)

    @Query("UPDATE launcher_prefs SET activeWindowId = :groupId WHERE id = 1")
    suspend fun updateActiveWindowId(groupId: String?)

    @Query("UPDATE launcher_prefs SET maximizedWindowId = :groupId, isGrandMinimized = 0 WHERE id = 1")
    suspend fun updatePrefsMaximizedWindowId(groupId: String?)

    @Query("UPDATE workspaces SET maximizedWindowId = :groupId WHERE id = :workspaceId")
    suspend fun updateWorkspaceMaximizedWindowId(workspaceId: String, groupId: String?)

    // Scroll states
    @Query("SELECT * FROM scroll_states")
    fun observeScrollStates(): Flow<List<ScrollStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScrollState(state: ScrollStateEntity)

    @Query("DELETE FROM scroll_states WHERE `key` LIKE :prefix")
    suspend fun deleteScrollStatesByPrefix(prefix: String)

    @Query("DELETE FROM scroll_states")
    suspend fun clearScrollStates()

    // Floating window positions
    @Query("SELECT * FROM window_positions")
    fun observeWindowPositions(): Flow<List<WindowPositionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWindowPosition(position: WindowPositionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWindowPositions(positions: List<WindowPositionEntity>)

    @Query("DELETE FROM window_positions WHERE `key` LIKE :prefix")
    suspend fun deleteWindowPositionsByPrefix(prefix: String)

    @Query("DELETE FROM window_positions")
    suspend fun clearWindowPositions()

    // App launch timestamps (for Recent smart window, Recent-First sorting, and quick relaunch)
    @Query("SELECT * FROM app_launches ORDER BY lastLaunchedAt DESC")
    fun observeAppLaunches(): Flow<List<AppLaunchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppLaunch(launch: AppLaunchEntity)

    @Query("DELETE FROM app_launches")
    suspend fun clearAppLaunches()
}
