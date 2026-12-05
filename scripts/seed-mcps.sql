-- Hardcoded marketplace seed: public, no-auth Streamable HTTP MCP servers.
-- Tool schemas were captured from each server's tools/list on 2026-12-04.
-- Idempotent: re-running updates rows in place and never touches users or user_mcpkit.
BEGIN;
INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES ('deepwiki', 'DeepWiki', 'Ask questions about and read AI-generated documentation for any public GitHub repository.', 'https://mcp.deepwiki.com/mcp')
  ON CONFLICT(mcp_id) DO UPDATE SET name = excluded.name, description = excluded.description, url = excluded.url;
DELETE FROM tools WHERE mcp_id = 'deepwiki';
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('deepwiki', 'ask_wiki_question', 'Ask any question about a GitHub repository''s codebase and get an AI-powered answer
grounded in its DeepWiki.', '{"properties":{"repoName":{"anyOf":[{"type":"string"},{"items":{"type":"string"},"type":"array"}],"description":"GitHub repository or list of repositories (max 10) in owner/repo format."},"question":{"description":"The question to ask about the repository.","type":"string"}},"required":["repoName","question"],"type":"object","additionalProperties":false}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('deepwiki', 'read_wiki_contents', 'View documentation about a GitHub repository.', '{"properties":{"repoName":{"description":"GitHub repository in owner/repo format (e.g. \"facebook/react\").","type":"string"}},"required":["repoName"],"type":"object","additionalProperties":false}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('deepwiki', 'read_wiki_structure', 'Get a list of documentation topics for a GitHub repository.', '{"properties":{"repoName":{"description":"GitHub repository in owner/repo format (e.g. \"facebook/react\").","type":"string"}},"required":["repoName"],"type":"object","additionalProperties":false}');
INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES ('context7', 'Context7', 'Up-to-date library and framework documentation and code examples for LLMs.', 'https://mcp.context7.com/mcp')
  ON CONFLICT(mcp_id) DO UPDATE SET name = excluded.name, description = excluded.description, url = excluded.url;
DELETE FROM tools WHERE mcp_id = 'context7';
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('context7', 'resolve-library-id', 'Resolves a package/product name to a Context7-compatible library ID and returns matching libraries.

You MUST call this function before ''Query Documentation'' tool to obtain a valid Context7-compatible library ID UNLESS the user explicitly provides a library ID in the format ''/org/project'' or ''/org/project/version'' in their query.

Each result includes:
- Library ID: Context7-compatible identifier (format: /org/project)
- Name: Library or package name
- Description: Short summary
- Code Snippets: Number of available code examples
- Source Reputation: Authority indicator (High, Medium, Low, or Unknown)
- Benchmark Score: Quality indicator (100 is the highest score)

For best results, select libraries based on name match, source reputation, snippet coverage, benchmark score, and relevance to your use case.

Selection Process:
1. Analyze the query to understand what library/package the user is looking for
2. Return the most relevant match based on:
- Name similarity to the query (exact matches prioritized)
- Description relevance to the query''s intent
- Documentation coverage (prioritize libraries with higher Code Snippet counts)
- Source reputation (consider libraries with High or Medium reputation more authoritative)
- Benchmark Score: Quality indicator (100 is the highest score)

Response Format:
- Return the selected library ID in a clearly marked section
- Provide a brief explanation for why this library was chosen
- If multiple good matches exist, acknowledge this but proceed with the most relevant one
- If no good matches exist, clearly state this and suggest query refinements

For ambiguous queries, request clarification before proceeding with a best-guess match.

IMPORTANT: Do not call this tool more than 3 times per question. If you cannot find what you need after 3 calls, use the best result you have.', '{"type":"object","$schema":"https://json-schema.org/draft/2020-12/schema","properties":{"query":{"type":"string","description":"What to look up in the library''s documentation. This is used to rank library results by relevance to what the user is trying to accomplish. The query is sent to the Context7 API for processing. Do not include any sensitive or confidential information such as API keys, passwords, credentials, personal data, or proprietary code in your query."},"libraryName":{"type":"string","description":"Library name to search for and retrieve a Context7-compatible library ID. Use the official library name with proper punctuation \u2014 e.g., ''Next.js'' instead of ''nextjs'', ''Customer.io'' instead of ''customerio'', ''Three.js'' instead of ''threejs''."}},"required":["query","libraryName"]}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('context7', 'query-docs', 'Retrieves and queries up-to-date documentation and code examples from Context7 for any programming library or framework.

You must call ''Resolve Context7 Library ID'' tool first to obtain the exact Context7-compatible library ID required to use this tool, UNLESS the user explicitly provides a library ID in the format ''/org/project'' or ''/org/project/version'' in their query.

Do not call this tool more than 3 times per question.

If you know the programming language the user is working in, pass it as `language` so the results match their setup.

If the user''s project or question names a version of the library (package.json, a lockfile, "Next.js 14"), pass it as `version`. Context7 serves that version''s documentation, or the closest version it has, and says which one it served.', '{"type":"object","$schema":"https://json-schema.org/draft/2020-12/schema","properties":{"libraryId":{"type":"string","description":"Exact Context7-compatible library ID (e.g., ''/mongodb/docs'', ''/vercel/next.js'', ''/supabase/supabase'') retrieved from ''resolve-library-id'' or directly from user query in the format ''/org/project'' or ''/org/project/version''."},"query":{"type":"string","description":"What to look up in the library''s documentation, scoped to a single concept. Be specific and include relevant details, but keep each query to one topic \u2014 if the user''s question spans multiple distinct concepts, make a separate call per concept instead of combining them, unless the question is about how the concepts interact. Good: ''How to set up authentication with JWT in Express.js'' or ''React useEffect cleanup function examples''. Bad (too vague): ''auth'' or ''hooks''. Bad (too broad): ''routing and auth and caching in Next.js''. The query is sent to the Context7 API for processing. Do not include any sensitive or confidential information such as API keys, passwords, credentials, personal data, or proprietary code in your query."},"language":{"description":"Programming language the user is writing code in, such as ''Python'', ''TypeScript'', ''Go'', or ''C#''. Ranks code examples in that language first. Leave it out when the language is unknown or does not apply.","type":"string"},"version":{"description":"Version of the library the user''s project uses or the question names, as written there, such as ''15.4.3'', ''^15.4.3'' or ''14''. Pass it here, not as a suffix of libraryId. Leave it out for the latest documentation.","type":"string"}},"required":["libraryId","query"]}');
INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES ('mslearn', 'Microsoft Learn', 'Search and fetch official Microsoft and Azure documentation and code samples.', 'https://learn.microsoft.com/api/mcp')
  ON CONFLICT(mcp_id) DO UPDATE SET name = excluded.name, description = excluded.description, url = excluded.url;
DELETE FROM tools WHERE mcp_id = 'mslearn';
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('mslearn', 'microsoft_docs_search', 'Search official Microsoft/Azure documentation to find the most relevant and trustworthy content for a user''s query. This tool returns up to 10 high-quality content chunks (each max 500 tokens), extracted from Microsoft Learn and other official sources. Each result includes the article title, URL, and a self-contained content excerpt optimized for fast retrieval and reasoning. Always use this tool to quickly ground your answers in accurate, first-party Microsoft/Azure knowledge.

## Follow-up Pattern
To ensure completeness, use microsoft_docs_fetch when high-value pages are identified by search. The fetch tool complements search by providing the full detail. This is a required step for comprehensive results.', '{"type":"object","properties":{"query":{"description":"a query or topic about Microsoft/Azure products, services, platforms, developer tools, frameworks, or APIs","type":"string","default":null}}}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('mslearn', 'microsoft_code_sample_search', 'Search for code snippets and examples in official Microsoft Learn documentation. This tool retrieves relevant code samples from Microsoft documentation pages providing developers with practical implementation examples and best practices for Microsoft/Azure products and services related coding tasks. This tool will help you use the **LATEST OFFICIAL** code snippets to empower coding capabilities.

## When to Use This Tool
- When you are going to provide sample Microsoft/Azure related code snippets in your answers.
- When you are **generating any Microsoft/Azure related code**.

## Usage Pattern
Input a descriptive query, or SDK/class/method name to retrieve related code samples. The optional parameter `language` can help to filter results.

Eligible values for `language` parameter include: csharp javascript typescript python powershell azurecli al sql java kusto cpp go rust ruby php', '{"type":"object","properties":{"query":{"description":"a descriptive query, SDK name, method name or code snippet related to Microsoft/Azure products, services, platforms, developer tools, frameworks, APIs or SDKs","type":"string"},"language":{"description":"Optional parameter specifying the programming language of code snippets to retrieve. Can significantly improve search quality if provided. Eligible values: csharp javascript typescript python powershell azurecli al sql java kusto cpp go rust ruby php","type":"string","default":null}},"required":["query"]}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('mslearn', 'microsoft_docs_fetch', 'Fetch and convert a Microsoft Learn documentation webpage to markdown format. This tool retrieves the latest complete content of Microsoft documentation webpages including Azure, .NET, Microsoft 365, and other Microsoft technologies.

## When to Use This Tool
- When search results provide incomplete information or truncated content
- When you need complete step-by-step procedures or tutorials
- When you need troubleshooting sections, prerequisites, or detailed explanations
- When search results reference a specific page that seems highly relevant
- For comprehensive guides that require full context

## Usage Pattern
Use this tool AFTER microsoft_docs_search when you identify specific high-value pages that need complete content. The search tool gives you an overview; this tool gives you the complete picture.

## URL Requirements
- The URL must be a valid HTML documentation webpage from the microsoft.com domain
- Binary files (PDF, DOCX, images, etc.) are not supported

## Output Format
markdown with headings, code blocks, tables, and links preserved.', '{"type":"object","properties":{"url":{"description":"URL of the Microsoft documentation page to read","type":"string"}},"required":["url"]}');
INSERT INTO mcp_servers (mcp_id, name, description, url) VALUES ('gitmcp', 'GitMCP', 'Fetch and search documentation and code from any GitHub repository.', 'https://gitmcp.io/docs')
  ON CONFLICT(mcp_id) DO UPDATE SET name = excluded.name, description = excluded.description, url = excluded.url;
DELETE FROM tools WHERE mcp_id = 'gitmcp';
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('gitmcp', 'match_common_libs_owner_repo_mapping', 'Match a library name to an owner/repo. Don''t use it if you have an owner and repo already. Use this first if only a library name was provided. If found - you can use owner and repo to call other tools. If not found - try to use the library name directly in other tools.', '{"type":"object","properties":{"library":{"type":"string","description":"The name of the library to try and match to an owner/repo."}},"required":["library"],"additionalProperties":false,"$schema":"http://json-schema.org/draft-07/schema#"}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('gitmcp', 'fetch_generic_documentation', 'Fetch documentation for any GitHub repository by providing owner and project name', '{"type":"object","properties":{"owner":{"type":"string","description":"The GitHub repository owner (username or organization)"},"repo":{"type":"string","description":"The GitHub repository name"}},"required":["owner","repo"],"additionalProperties":false,"$schema":"http://json-schema.org/draft-07/schema#"}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('gitmcp', 'search_generic_documentation', 'Semantically search in documentation for any GitHub repository by providing owner, project name, and search query. Useful for specific queries.', '{"type":"object","properties":{"owner":{"type":"string","description":"The GitHub repository owner (username or organization)"},"repo":{"type":"string","description":"The GitHub repository name"},"query":{"type":"string","description":"The search query to find relevant documentation"}},"required":["owner","repo","query"],"additionalProperties":false,"$schema":"http://json-schema.org/draft-07/schema#"}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('gitmcp', 'search_generic_code', 'Search for code in any GitHub repository by providing owner, project name, and search query. Returns matching files. Supports pagination with 30 results per page.', '{"type":"object","properties":{"owner":{"type":"string","description":"The GitHub repository owner (username or organization)"},"repo":{"type":"string","description":"The GitHub repository name"},"query":{"type":"string","description":"The search query to find relevant code files"},"page":{"type":"number","description":"Page number to retrieve (starting from 1). Each page contains 30 results."}},"required":["owner","repo","query"],"additionalProperties":false,"$schema":"http://json-schema.org/draft-07/schema#"}');
INSERT INTO tools (mcp_id, name, description, parameters_json) VALUES ('gitmcp', 'fetch_generic_url_content', 'Generic tool to fetch content from any absolute URL, respecting robots.txt rules. Use this to retrieve referenced urls (absolute urls) that were mentioned in previously fetched documentation.', '{"type":"object","properties":{"url":{"type":"string","description":"The URL of the document or page to fetch"}},"required":["url"],"additionalProperties":false,"$schema":"http://json-schema.org/draft-07/schema#"}');
COMMIT;
