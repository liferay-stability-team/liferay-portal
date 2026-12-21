/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.app.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.app.service.test.util.DLAppServiceTestUtil;
import com.liferay.document.library.kernel.exception.DuplicateFolderNameException;
import com.liferay.document.library.kernel.exception.InvalidFolderException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.document.library.kernel.model.DLFileShortcut;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.test.util.BaseDLAppTestCase;
import com.liferay.document.library.workflow.WorkflowHandlerInvocationCounter;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.FileShortcut;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alexander Chow
 */
@RunWith(Arquillian.class)
public class DLAppServiceWhenCopyingAFolderTest extends BaseDLAppTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testShouldCallWorkflowHandler() throws Exception {
		try (WorkflowHandlerInvocationCounter<DLFileEntry>
				workflowHandlerInvocationCounter =
					new WorkflowHandlerInvocationCounter<>(
						DLFileEntryConstants.getClassName())) {

			ServiceContext serviceContext =
				ServiceContextTestUtil.getServiceContext(group.getGroupId());

			Folder folder = dlAppService.addFolder(
				null, group.getGroupId(), parentFolder.getFolderId(),
				RandomTestUtil.randomString(), StringPool.BLANK,
				serviceContext);

			DLAppServiceTestUtil.addFileEntry(
				group.getGroupId(), folder.getFolderId());

			Assert.assertEquals(
				1,
				workflowHandlerInvocationCounter.getCount(
					"updateStatus", Object.class, int.class, Map.class));

			dlAppService.copyFolder(
				folder.getRepositoryId(), folder.getFolderId(),
				parentFolder.getParentFolderId(), folder.getName(),
				folder.getDescription(), serviceContext);

			Assert.assertEquals(
				2,
				workflowHandlerInvocationCounter.getCount(
					"updateStatus", Object.class, int.class, Map.class));
		}
	}

	@Test
	public void testShouldFailIfDestinationIsSameFolder()
		throws PortalException {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		try {
			dlAppService.copyFolder(
				group.getGroupId(), parentFolder.getFolderId(),
				group.getGroupId(), parentFolder.getFolderId(), new HashMap<>(),
				null, serviceContext);

			Assert.fail();
		}
		catch (InvalidFolderException invalidFolderException1) {
			InvalidFolderException invalidFolderException2 =
				new InvalidFolderException(
					InvalidFolderException.CANNOT_COPY_INTO_ITSELF,
					parentFolder.getFolderId());

			Assert.assertEquals(
				invalidFolderException1.getMessageKey(),
				invalidFolderException2.getMessageKey());
			Assert.assertEquals(
				invalidFolderException1.getFolderId(),
				invalidFolderException2.getFolderId());
		}
	}

	@Test
	public void testShouldFailIfDestinationIsSubfolder()
		throws PortalException {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Folder folder = dlAppService.addFolder(
			null, group.getGroupId(), parentFolder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK, serviceContext);

		try {
			dlAppService.copyFolder(
				group.getGroupId(), parentFolder.getFolderId(),
				group.getGroupId(), folder.getFolderId(), new HashMap<>(), null,
				serviceContext);

			Assert.fail();
		}
		catch (InvalidFolderException invalidFolderException1) {
			InvalidFolderException invalidFolderException2 =
				new InvalidFolderException(
					InvalidFolderException.CANNOT_COPY_INTO_CHILD_FOLDER,
					folder.getFolderId());

			Assert.assertEquals(
				invalidFolderException1.getMessageKey(),
				invalidFolderException2.getMessageKey());
			Assert.assertEquals(
				invalidFolderException1.getFolderId(),
				invalidFolderException2.getFolderId());
		}
	}

	@Test(expected = DuplicateFolderNameException.class)
	public void testShouldFailIfUsingSameNameAndDestinationIsParentFolder()
		throws PortalException {

		dlAppService.copyFolder(
			group.getGroupId(), parentFolder.getFolderId(), group.getGroupId(),
			parentFolder.getParentFolderId(), new HashMap<>(), null,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));
	}

	@Test
	public void testShouldKeepResourcePermissionsBetweenDifferentSites()
		throws Exception {

		_testShouldKeepResourcePermissions(
			targetGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);
	}

	@Test
	public void testShouldKeepResourcePermissionsWithinSameSite()
		throws Exception {

		Folder folder = dlAppService.addFolder(
			null, group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		_testShouldKeepResourcePermissions(
			group.getGroupId(), folder.getFolderId());
	}

	@Test
	public void testShouldSucceedBetweenDifferentSites() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Map<String, List<String>> fileNamesMap = _createFileNamesMap(3);

		_addFoldersAndFileEntries(fileNamesMap, serviceContext);

		Folder folder = dlAppService.copyFolder(
			group.getGroupId(), parentFolder.getFolderId(),
			targetGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, new HashMap<>(), null,
			serviceContext);

		Assert.assertEquals(parentFolder.getName(), folder.getName());
		AssertUtils.assertEquals(fileNamesMap, _getFileNamesMap(folder));
	}

	private void _addFoldersAndFileEntries(
			Map<String, List<String>> fileNamesMap,
			ServiceContext serviceContext)
		throws Exception {

		for (Map.Entry<String, List<String>> entry : fileNamesMap.entrySet()) {
			Folder folder = dlAppService.addFolder(
				null, group.getGroupId(), parentFolder.getFolderId(),
				entry.getKey(), StringPool.BLANK, serviceContext);

			for (String fileName : entry.getValue()) {
				DLAppServiceTestUtil.addFileEntry(
					group.getGroupId(), folder.getFolderId(), fileName);
			}
		}
	}

	private void _assertResourcePermissions(
		String name, long sourcePrimKey, long targetPrimKey) {

		Assert.assertEquals(
			_getActionIdsMap(name, sourcePrimKey),
			_getActionIdsMap(name, targetPrimKey));
	}

	private Map<String, List<String>> _createFileNamesMap(int foldersCount) {
		Map<String, List<String>> fileNamesMap = HashMap.newHashMap(
			foldersCount);

		List<String> folderNames = ListUtil.fromArray(
			RandomTestUtil.randomStrings(foldersCount));

		for (int i = 0; i < foldersCount; i++) {
			List<String> fileNames = new ArrayList<>(i);

			if (i > 0) {
				Collections.addAll(fileNames, RandomTestUtil.randomStrings(i));
			}

			Collections.sort(fileNames);
			fileNamesMap.put(folderNames.get(i), fileNames);
		}

		return fileNamesMap;
	}

	private Map<Long, Long> _getActionIdsMap(String name, long primKey) {
		Map<Long, Long> actionIdsMap = new HashMap<>();

		for (ResourcePermission resourcePermission :
				ResourcePermissionLocalServiceUtil.getResourcePermissions(
					group.getCompanyId(), name,
					ResourceConstants.SCOPE_INDIVIDUAL,
					String.valueOf(primKey))) {

			actionIdsMap.put(
				resourcePermission.getRoleId(),
				resourcePermission.getActionIds());
		}

		return actionIdsMap;
	}

	private Map<String, List<String>> _getFileNamesMap(Folder parentFolder)
		throws Exception {

		Map<String, List<String>> fileNamesMap = new HashMap<>();

		List<Folder> folders = dlAppService.getFolders(
			parentFolder.getRepositoryId(), parentFolder.getFolderId());

		for (Folder folder : folders) {
			List<FileEntry> fileEntries = dlAppService.getFileEntries(
				parentFolder.getRepositoryId(), folder.getFolderId());

			List<String> fileNames = new ArrayList<>();

			fileEntries.forEach(
				fileEntry -> fileNames.add(fileEntry.getFileName()));

			Collections.sort(fileNames);
			fileNamesMap.put(folder.getName(), fileNames);
		}

		return fileNamesMap;
	}

	private void _setResourcePermissions(
			String name, long primKey, String roleName, String... actionIds)
		throws Exception {

		Role role = RoleLocalServiceUtil.getRole(
			group.getCompanyId(), roleName);

		ResourcePermissionLocalServiceUtil.setResourcePermissions(
			group.getCompanyId(), name, ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(primKey), role.getRoleId(), actionIds);
	}

	private void _testShouldKeepResourcePermissions(
			long targetGroupId, long targetParentFolderId)
		throws Exception {

		_setResourcePermissions(
			DLFolder.class.getName(), parentFolder.getFolderId(),
			RoleConstants.GUEST);
		_setResourcePermissions(
			DLFolder.class.getName(), parentFolder.getFolderId(),
			RoleConstants.POWER_USER, ActionKeys.VIEW);

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		Folder subfolder = dlAppService.addFolder(
			null, group.getGroupId(), parentFolder.getFolderId(),
			RandomTestUtil.randomString(), StringPool.BLANK, serviceContext);

		_setResourcePermissions(
			DLFolder.class.getName(), subfolder.getFolderId(),
			RoleConstants.GUEST);
		_setResourcePermissions(
			DLFolder.class.getName(), subfolder.getFolderId(),
			RoleConstants.POWER_USER, ActionKeys.UPDATE, ActionKeys.VIEW);

		FileEntry fileEntry = DLAppServiceTestUtil.addFileEntry(
			group.getGroupId(), parentFolder.getFolderId());

		FileShortcut fileShortcut = dlAppService.addFileShortcut(
			null, group.getGroupId(), subfolder.getFolderId(),
			fileEntry.getFileEntryId(), serviceContext);

		_setResourcePermissions(
			DLFileShortcut.class.getName(), fileShortcut.getFileShortcutId(),
			RoleConstants.GUEST);
		_setResourcePermissions(
			DLFileShortcut.class.getName(), fileShortcut.getFileShortcutId(),
			RoleConstants.POWER_USER, ActionKeys.DELETE, ActionKeys.VIEW);

		Folder targetFolder = dlAppService.copyFolder(
			group.getGroupId(), parentFolder.getFolderId(), targetGroupId,
			targetParentFolderId, new HashMap<>(), null, serviceContext);

		_assertResourcePermissions(
			DLFolder.class.getName(), parentFolder.getFolderId(),
			targetFolder.getFolderId());

		Folder targetSubfolder = dlAppService.getFolder(
			targetGroupId, targetFolder.getFolderId(), subfolder.getName());

		_assertResourcePermissions(
			DLFolder.class.getName(), subfolder.getFolderId(),
			targetSubfolder.getFolderId());

		List<Object> fileEntriesAndFileShortcuts =
			dlAppService.getFileEntriesAndFileShortcuts(
				targetGroupId, targetSubfolder.getFolderId(),
				WorkflowConstants.STATUS_ANY, QueryUtil.ALL_POS,
				QueryUtil.ALL_POS);

		FileShortcut targetFileShortcut =
			(FileShortcut)fileEntriesAndFileShortcuts.get(0);

		_assertResourcePermissions(
			DLFileShortcut.class.getName(), fileShortcut.getFileShortcutId(),
			targetFileShortcut.getFileShortcutId());
	}

}