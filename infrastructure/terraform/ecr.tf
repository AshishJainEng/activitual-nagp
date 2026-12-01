resource "aws_ecr_repository" "services" {
  for_each             = toset(["auth-service", "activity-service", "tracking-service", "analytics-service", "recommendation-service"])
  name                 = each.value
  image_tag_mutability = "MUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }

  encryption_configuration {
    encryption_type = "AES256"
  }
}

resource "aws_ecr_lifecycle_policy" "services_policy" {
  for_each   = aws_ecr_repository.services
  repository = each.value.name

  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep the 30 most recent or newest 30 days"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 30
      }
      action = {
        type = "expire"
      }
    }]
  })
}

output "ecr_repository_urls" {
  description = "ECR repository URLs for all microservices"
  value       = { for name, repo in aws_ecr_repository.services : name => repo.repository_url }
}
