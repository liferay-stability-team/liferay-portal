/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetTagLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.group.provider.SiteConnectedGroupGroupProvider;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryConstants;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.ResourcePermission;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alicia García
 */
@RunWith(Arquillian.class)
public class
	DepotEntryDLAppServiceWhenCopyingWithAssetCategoriesAndAssetTagsTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_depotEntry = _addDepotEntry();

		_depotGroup = _groupLocalService.getGroup(_depotEntry.getGroupId());

		_depotParentFolder = _dlAppService.addFolder(
			null, _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Test Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_depotGroup.getGroupId(), TestPropsValues.getUserId()));

		_group = GroupTestUtil.addGroup();

		_groupParentFolder = _dlAppService.addFolder(
			null, _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, "Target Test Folder",
			RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _depotGroup.getGroupId(),
				"Vocabulary", new ServiceContext());

		_assetCategory = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _depotGroup.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			new ServiceContext());
	}

	@Test
	public void testCopyFileShouldCopyAssetCategoriesToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new long[] {_assetCategory.getCategoryId()},
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertArrayEquals(
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()),
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry2.getFileEntryId()));
	}

	@Test
	public void testCopyFileShouldCopyAssetTagsToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new String[] {assetTagName},
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertArrayEquals(
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()),
			_assetTagLocalService.getTagNames(
				className, fileEntry2.getFileEntryId()));
	}

	@Test
	public void testCopyFileShouldNotCopyAssetCategoriesToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new long[] {_assetCategory.getCategoryId()},
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetCategoryLocalService.getCategoryIds(
					className, fileEntry2.getFileEntryId())));
	}

	@Test
	public void testCopyFileShouldNotCopyAssetTagsToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			new String[] {assetTagName},
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()));

		FileEntry fileEntry2 = _dlAppService.copyFileEntry(
			fileEntry1.getFileEntryId(), _groupParentFolder.getFolderId(),
			_groupParentFolder.getGroupId(),
			DLFileEntryTypeConstants.FILE_ENTRY_TYPE_ID_BASIC_DOCUMENT,
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				_groupParentFolder.getGroupId()));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetTagLocalService.getTagNames(
					className, fileEntry2.getFileEntryId())));
	}

	@Test
	public void testCopyFolderShouldCopyAssetCategoriesAndAssetTagsToRelatedGroup()
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		FileEntry fileEntry1 = _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			_depotParentFolder.getFolderId(), _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		Folder folder = _dlAppService.copyFolder(
			_depotGroup.getGroupId(), _depotParentFolder.getFolderId(),
			_group.getGroupId(), _groupParentFolder.getFolderId(),
			new HashMap<>(),
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_group.getGroupId(), folder.getFolderId());

		FileEntry fileEntry2 = fileEntries.get(0);

		Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

		String className = DLFileEntryConstants.getClassName();

		Assert.assertArrayEquals(
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry1.getFileEntryId()),
			_assetCategoryLocalService.getCategoryIds(
				className, fileEntry2.getFileEntryId()));

		Assert.assertArrayEquals(
			_assetTagLocalService.getTagNames(
				className, fileEntry1.getFileEntryId()),
			_assetTagLocalService.getTagNames(
				className, fileEntry2.getFileEntryId()));
	}

	@Test
	public void testCopyFolderShouldMapDefaultGroupRoleFromDepotToSite()
		throws Exception {

		FileEntry fileEntry = _addFileEntry(_depotParentFolder);

		Folder folder = _copyFolder(_depotParentFolder, _groupParentFolder);

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_group.getGroupId(), folder.getFolderId());

		FileEntry targetFileEntry = fileEntries.get(0);

		Role siteMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.SITE_MEMBER);
		Role userRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.USER);

		_assertMappedResourcePermission(
			DLFolder.class.getName(), _depotParentFolder.getFolderId(),
			userRole, folder.getFolderId(), siteMemberRole);
		_assertMappedResourcePermission(
			DLFileEntry.class.getName(), fileEntry.getFileEntryId(), userRole,
			targetFileEntry.getFileEntryId(), siteMemberRole);

		_user = UserTestUtil.addUser();

		Assert.assertFalse(
			_hasFolderPermission(folder, ActionKeys.ADD_DOCUMENT));

		_userLocalService.addGroupUser(_group.getGroupId(), _user);

		Assert.assertTrue(
			_hasFolderPermission(folder, ActionKeys.ADD_DOCUMENT));
	}

	@Test
	public void testCopyFolderShouldMapDefaultGroupRoleFromSiteToDepot()
		throws Exception {

		Role guestRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_groupParentFolder.getFolderId()),
			guestRole.getRoleId(), new String[0]);

		Role siteMemberRole = _roleLocalService.getRole(
			_group.getCompanyId(), RoleConstants.SITE_MEMBER);

		_resourcePermissionLocalService.setResourcePermissions(
			_group.getCompanyId(), DLFolder.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(_groupParentFolder.getFolderId()),
			siteMemberRole.getRoleId(),
			new String[] {
				ActionKeys.ADD_DOCUMENT, ActionKeys.DELETE, ActionKeys.VIEW
			});

		FileEntry fileEntry = _addFileEntry(_groupParentFolder);

		Folder folder = _copyFolder(_groupParentFolder, _depotParentFolder);

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_depotGroup.getGroupId(), folder.getFolderId());

		FileEntry targetFileEntry = fileEntries.get(0);

		_assertMappedResourcePermission(
			DLFileEntry.class.getName(), fileEntry.getFileEntryId(),
			siteMemberRole, targetFileEntry.getFileEntryId(),
			_roleLocalService.getRole(
				_group.getCompanyId(), RoleConstants.USER));

		_user = UserTestUtil.addUser();

		_userLocalService.addGroupUser(_depotGroup.getGroupId(), _user);

		Assert.assertTrue(
			_hasFolderPermission(folder, ActionKeys.ADD_DOCUMENT));
		Assert.assertFalse(
			_hasFolderPermission(folder, ActionKeys.ADD_SUBFOLDER));
		Assert.assertFalse(_hasFolderPermission(folder, ActionKeys.DELETE));
		Assert.assertTrue(_hasFolderPermission(folder, ActionKeys.VIEW));
	}

	@Test
	public void testCopyFolderShouldNotCopyAssetCategoriesNorAssetTagsToUnrelatedGroup()
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId());

		serviceContext.setAssetCategoryIds(
			new long[] {_assetCategory.getCategoryId()});

		String assetTagName = RandomTestUtil.randomString();

		_addAssetTag(_depotGroup.getGroupId(), assetTagName);

		serviceContext.setAssetTagNames(new String[] {assetTagName});

		_dlAppService.addFileEntry(
			RandomTestUtil.randomString(), _depotGroup.getGroupId(),
			_depotParentFolder.getFolderId(), _FILE_NAME,
			ContentTypes.TEXT_PLAIN, _FILE_NAME, StringPool.BLANK,
			StringPool.BLANK, StringPool.BLANK, new byte[0], null, null, null,
			serviceContext);

		Folder folder = _dlAppService.copyFolder(
			_depotGroup.getGroupId(), _depotParentFolder.getFolderId(),
			_group.getGroupId(), _groupParentFolder.getFolderId(),
			new HashMap<>(),
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					_groupParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(_depotGroup.getGroupId()));

		List<FileEntry> fileEntries = _dlAppService.getFileEntries(
			_group.getGroupId(), folder.getFolderId());

		FileEntry fileEntry = fileEntries.get(0);

		Assert.assertEquals(fileEntries.toString(), 1, fileEntries.size());

		String className = DLFileEntryConstants.getClassName();

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetCategoryLocalService.getCategoryIds(
					className, fileEntry.getFileEntryId())));

		Assert.assertTrue(
			ArrayUtil.isEmpty(
				_assetTagLocalService.getTagNames(
					className, fileEntry.getFileEntryId())));
	}

	private void _addAssetTag(long groupId, String assetTagName)
		throws Exception {

		long userId = TestPropsValues.getUserId();

		_assetTagLocalService.addTag(
			null, userId, groupId, assetTagName,
			ServiceContextTestUtil.getServiceContext(groupId, userId));
	}

	private DepotEntry _addDepotEntry() throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			TestPropsValues.getUserId(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), "name"
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), "description"
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		_depotEntries.add(depotEntry);

		return depotEntry;
	}

	private FileEntry _addFileEntry(Folder folder) throws Exception {
		return _dlAppService.addFileEntry(
			RandomTestUtil.randomString(), folder.getGroupId(),
			folder.getFolderId(), _FILE_NAME, ContentTypes.TEXT_PLAIN,
			_FILE_NAME, StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			new byte[0], null, null, null,
			ServiceContextTestUtil.getServiceContext(folder.getGroupId()));
	}

	private void _assertMappedResourcePermission(
			String name, long sourcePrimKey, Role sourceRole,
			long targetPrimKey, Role targetRole)
		throws Exception {

		ResourcePermission sourceResourcePermission =
			_resourcePermissionLocalService.getResourcePermission(
				sourceRole.getCompanyId(), name,
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(sourcePrimKey), sourceRole.getRoleId());

		ResourcePermission targetResourcePermission =
			_resourcePermissionLocalService.fetchResourcePermission(
				targetRole.getCompanyId(), name,
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(targetPrimKey), targetRole.getRoleId());

		Assert.assertNotNull(targetResourcePermission);
		Assert.assertEquals(
			sourceResourcePermission.getActionIds(),
			targetResourcePermission.getActionIds());

		Assert.assertNull(
			_resourcePermissionLocalService.fetchResourcePermission(
				sourceRole.getCompanyId(), name,
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(targetPrimKey), sourceRole.getRoleId()));
	}

	private Folder _copyFolder(Folder sourceFolder, Folder targetParentFolder)
		throws Exception {

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_depotEntry.getDepotEntryId(), _group.getGroupId());

		return _dlAppService.copyFolder(
			sourceFolder.getRepositoryId(), sourceFolder.getFolderId(),
			targetParentFolder.getRepositoryId(),
			targetParentFolder.getFolderId(), new HashMap<>(),
			_siteConnectedGroupGroupProvider.
				getCurrentAndAncestorSiteAndDepotGroupIds(
					targetParentFolder.getGroupId()),
			ServiceContextTestUtil.getServiceContext(
				targetParentFolder.getGroupId()));
	}

	private boolean _hasFolderPermission(Folder folder, String actionId)
		throws Exception {

		return _dlFolderModelResourcePermission.contains(
			PermissionCheckerFactoryUtil.create(_user), folder.getFolderId(),
			actionId);
	}

	private static final String _FILE_NAME = "Title.txt";

	private AssetCategory _assetCategory;

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetTagLocalService _assetTagLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@DeleteAfterTestRun
	private final List<DepotEntry> _depotEntries = new ArrayList<>();

	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _depotGroup;

	private Folder _depotParentFolder;

	@Inject
	private DLAppService _dlAppService;

	@Inject(
		filter = "model.class.name=com.liferay.document.library.kernel.model.DLFolder"
	)
	private ModelResourcePermission<DLFolder> _dlFolderModelResourcePermission;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private Folder _groupParentFolder;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private SiteConnectedGroupGroupProvider _siteConnectedGroupGroupProvider;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}