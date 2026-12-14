import unittest
from unittest.mock import patch

import dependency_sync


class DependencySyncTest(unittest.TestCase):
    def test_pinned_migration_never_fetches_or_commits(self):
        with patch.object(dependency_sync, "read", return_value="id 'org.wpilib.GradleRIO'"), \
                patch.object(dependency_sync, "stable_versions") as fetch, \
                patch.object(dependency_sync.subprocess, "run") as git, \
                patch.object(dependency_sync, "output") as output:
            dependency_sync.update(None)
        fetch.assert_not_called()
        git.assert_not_called()
        output.assert_called_once_with("result", "none")


if __name__ == "__main__":
    unittest.main()
