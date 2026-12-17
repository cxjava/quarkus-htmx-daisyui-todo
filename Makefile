MVN := ./mvnw
VERSIONS := org.codehaus.mojo:versions-maven-plugin
# 不检查 BOM / dependencyManagement，只看项目直接声明的、有新版本的依赖
FILTER := -DprocessDependencyManagement=false -DprocessDependencyManagementTransitive=false -DonlyProjectDependencies=true -DonlyUpgradable=true

.PHONY: help dev test package clean updates updates-props update-props d t p c u up uu

# 简写
d: dev
t: test
p: package
c: clean
u: updates
up: updates-props
uu: update-props

help: ## 显示所有命令
	@grep -E '^[a-z-]+:.*##' $(MAKEFILE_LIST) | awk -F':.*## ' '{printf "  make %-14s %s\n", $$1, $$2}'

dev: ## 启动开发模式 (http://localhost:8080)
	$(MVN) quarkus:dev

test: ## 运行测试
	$(MVN) test

package: ## 打包到 target/quarkus-app
	$(MVN) package

clean: ## 清理 target
	$(MVN) clean

updates: ## 查看依赖和插件的可用更新
	$(MVN) $(VERSIONS):display-dependency-updates $(VERSIONS):display-plugin-updates $(FILTER)

updates-props: ## 查看 <properties> 里版本属性的可用更新
	$(MVN) $(VERSIONS):display-property-updates

update-props: ## 更新 pom 里的版本属性（建议 git 干净时运行，再 git diff 检查）
	$(MVN) $(VERSIONS):update-properties -DallowMajorUpdates=false -DgenerateBackupPoms=false
