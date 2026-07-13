import unittest
from unittest.mock import patch

from app.ai.smart_light_agent import _build_system_prompt


class SmartLightAgentPromptTest(unittest.TestCase):
    @patch("app.ai.smart_light_agent._list_all_configs", return_value=[])
    def test_system_prompt_defines_agent_router_identity(self, _mock_configs):
        prompt = _build_system_prompt()

        self.assertIn("你的名称是 AgentRouter 智能助手", prompt)


if __name__ == "__main__":
    unittest.main()
