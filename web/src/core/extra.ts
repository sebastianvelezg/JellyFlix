/**
 * The part of the core that only some screens need: the administration, Live TV, plugins, statistics and the comic reader. Their
 * values are kept out of the core barrel (index.ts) on purpose: everything the barrel exports is loaded with the first screen, and
 * these bring large parts of the Jellyfin API client with them. Import them from here (types stay in the barrel; they cost nothing).
 */
export {
  MAX_PICTURE_BYTES,
  PICTURE_KINDS,
  PICTURE_TYPES,
  applyIdentity,
  checkPictureFile,
  deletePicture,
  describeProviderIds,
  downloadPicture,
  getEditableItem,
  getPictureChoices,
  getPictures,
  pictureShapeWarning,
  refreshItem,
  saveItem,
  searchIdentity,
  toCandidate,
  uploadPicture,
} from './admin'
export {
  ACTIVITY_PAGE,
  ADMIN_SERVER_TEXTS,
  BATCH_LIMIT,
  MESSAGE_LIMIT,
  MIN_PASSWORD,
  POLICY_LABELS,
  TITLE_PAGE,
  applyPolicyFields,
  batchProblem,
  cleanTag,
  confirmsName,
  createUser,
  deleteTitle,
  describeBatch,
  diffPolicy,
  findTitles,
  getActivity,
  getAdminDevices,
  getAdminSessions,
  getAdminUsers,
  getApiKeys,
  getLibraries,
  getServerSummary,
  getUserPolicy,
  isLastAdmin,
  newUserProblems,
  performFor,
  policyFieldsOf,
  policyProblems,
  removeDevice,
  revokeApiKey,
  runBatch,
  savePolicy,
  scanAllLibraries,
  secretHint,
  sendSessionMessage,
  setUserPassword,
  stopSessionPlayback,
  toAdminSession,
} from './adminServer'
export {
  findPlugin,
  getPlugins,
  getScanStatus,
  getTasks,
  scanSeason,
  startTask,
  stopTask,
  SUPPORTED_PLUGINS,
  tasksOf,
} from './plugins'
export {
  categoryFilter,
  channelLogoUrl,
  CHANNEL_PAGE_SIZE,
  getChannel,
  CHANNEL_SEARCH_LIMIT,
  getChannels,
  getGuide,
  guideBlocks,
  guideStart,
  isOnNow,
  matchesChannel,
  neighbourChannel,
  programProgress,
  splitChannelName,
  toChannel,
  toProgram,
} from './liveTv'
export {
  MONTHS_SHOWN,
  STATS_LIMIT,
  buildStats,
  getWatchedTitles,
} from './stats'
export {
  buildPlayHistory,
  cleanUserId,
  getPlayHistory,
  isConverted,
  parseTable,
  playbackQueries,
  windowStart,
} from './playbackReporting'
export {
  openComic,
} from './comic'
export {
  textOf,
  unpack,
} from './zip'

// Styled subtitles: the video API of the SDK is big, so the player's lazy code asks for it here and not in the index.
export { fetchFontAttachments, fetchSubtitleAss } from './subtitlesStyled'
