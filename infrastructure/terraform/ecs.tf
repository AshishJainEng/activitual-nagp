resource "aws_ecs_cluster" "main" {
  name = "activityual-cluster"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }
}

resource "aws_iam_role" "ecs_execution_role" {
  name = "activityual-ecs-execution-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Action = "sts:AssumeRole"
        Effect = "Allow"
        Principal = {
          Service = "ecs-tasks.amazonaws.com"
        }
      }
    ]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_execution_attach" {
  role       = aws_iam_role.ecs_execution_role.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

resource "aws_iam_role" "ecs_task_role" {
  name = "activityual-ecs-task-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Action = "sts:AssumeRole"
        Effect = "Allow"
        Principal = {
          Service = "ecs-tasks.amazonaws.com"
        }
      }
    ]
  })
}

resource "aws_iam_policy" "ecs_task_policy" {
  name = "activityual-ecs-task-policy"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Action = [
          "events:PutEvents"
        ]
        Resource = aws_cloudwatch_event_bus.activityual.arn
      },
      {
        Effect = "Allow"
        Action = [
          "dynamodb:GetItem",
          "dynamodb:Query",
          "dynamodb:Scan"
        ]
        Resource = [
          aws_dynamodb_table.analytics.arn,
          aws_dynamodb_table.recommendations.arn
        ]
      },
      {
        Effect = "Allow"
        Action = [
          "secretsmanager:GetSecretValue"
        ]
        Resource = "*"
      }
    ]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_task_attach" {
  role       = aws_iam_role.ecs_task_role.name
  policy_arn = aws_iam_policy.ecs_task_policy.arn
}

resource "aws_lb" "alb" {
  name               = "activityual-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = aws_subnet.public[*].id
}

resource "aws_lb_target_group" "auth" {
  name        = "tg-auth-service"
  port        = 8081
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
  }
}

resource "aws_lb_target_group" "activity" {
  name        = "tg-activity-service"
  port        = 8082
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
  }
}

resource "aws_lb_target_group" "tracking" {
  name        = "tg-tracking-service"
  port        = 8083
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
  }
}

resource "aws_lb_target_group" "analytics" {
  name        = "tg-analytics-service"
  port        = 8084
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
  }
}

resource "aws_lb_target_group" "recommendation" {
  name        = "tg-recommendation-service"
  port        = 8085
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    timeout             = 5
    interval            = 30
  }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.alb.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"
    fixed_response {
      content_type = "application/json"
      message_body = "{\"message\":\"Activityual API Gateway\"}"
      status_code  = "200"
    }
  }
}

resource "aws_iam_role_policy" "ecs_execution_secrets" {
  name = "activityual-ecs-secrets-access"
  role = aws_iam_role.ecs_execution_role.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["secretsmanager:GetSecretValue"]
      Resource = aws_secretsmanager_secret.app_secrets.arn
    }]
  })
}

resource "aws_lb_listener_rule" "auth_rule" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 10

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.auth.arn
  }

  condition {
    path_pattern {
      values = ["/api/auth/*"]
    }
  }
}

resource "aws_lb_listener_rule" "activity_rule" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 20

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.activity.arn
  }

  condition {
    path_pattern {
      values = ["/api/activities/*"]
    }
  }
}

resource "aws_lb_listener_rule" "tracking_rule" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 30

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.tracking.arn
  }

  condition {
    path_pattern {
      values = ["/api/tracking/*"]
    }
  }
}

resource "aws_lb_listener_rule" "analytics_rule" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 40

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.analytics.arn
  }

  condition {
    path_pattern {
      values = ["/api/analytics/*", "/api/events/*"]
    }
  }
}

resource "aws_lb_listener_rule" "recommendation_rule" {
  listener_arn = aws_lb_listener.http.arn
  priority     = 50

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.recommendation.arn
  }

  condition {
    path_pattern {
      values = ["/api/recommendations/*"]
    }
  }
}

resource "aws_cloudwatch_log_group" "ecs_logs" {
  name              = "/ecs/activityual"
  retention_in_days = 30
}

locals {
  services = {
    auth = {
      name         = "auth-service"
      port         = 8081
      target_group = aws_lb_target_group.auth.arn
      env = [
        { name = "RDS_ENDPOINT", value = aws_db_instance.auth.address },
        { name = "RDS_DB_NAME", value = "activityual_auth" },
        { name = "AWS_REGION", value = var.aws_region }
      ]
      secrets = [
        { name = "RDS_USERNAME", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_USERNAME::" },
        { name = "RDS_PASSWORD", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_PASSWORD::" },
        { name = "JWT_SECRET", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:JWT_SECRET::" }
      ]
    }
    activity = {
      name         = "activity-service"
      port         = 8082
      target_group = aws_lb_target_group.activity.arn
      env = [
        { name = "RDS_ENDPOINT", value = aws_db_instance.activity.address },
        { name = "RDS_DB_NAME", value = "activityual_activity" },
        { name = "AWS_REGION", value = var.aws_region }
      ]
      secrets = [
        { name = "RDS_USERNAME", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_USERNAME::" },
        { name = "RDS_PASSWORD", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_PASSWORD::" },
        { name = "JWT_SECRET", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:JWT_SECRET::" }
      ]
    }
    tracking = {
      name         = "tracking-service"
      port         = 8083
      target_group = aws_lb_target_group.tracking.arn
      env = [
        { name = "RDS_ENDPOINT", value = aws_db_instance.tracking.address },
        { name = "RDS_DB_NAME", value = "activityual_tracking" },
        { name = "EVENTBRIDGE_BUS_NAME", value = aws_cloudwatch_event_bus.activityual.name },
        { name = "ANALYTICS_EVENT_ENDPOINT", value = "http://${aws_lb.alb.dns_name}/api/events/activity-completed" },
        { name = "AWS_REGION", value = var.aws_region }
      ]
      secrets = [
        { name = "RDS_USERNAME", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_USERNAME::" },
        { name = "RDS_PASSWORD", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:DB_PASSWORD::" },
        { name = "JWT_SECRET", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:JWT_SECRET::" }
      ]
    }
    analytics = {
      name         = "analytics-service"
      port         = 8084
      target_group = aws_lb_target_group.analytics.arn
      env = [
        { name = "AWS_REGION", value = var.aws_region },
        { name = "DYNAMODB_ANALYTICS_TABLE", value = aws_dynamodb_table.analytics.name },
        { name = "RECOMMENDATION_SYNC_ENDPOINT", value = "http://${aws_lb.alb.dns_name}/api/recommendations/sync" }
      ]
      secrets = [
        { name = "JWT_SECRET", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:JWT_SECRET::" }
      ]
    }
    recommendation = {
      name         = "recommendation-service"
      port         = 8085
      target_group = aws_lb_target_group.recommendation.arn
      env = [
        { name = "AWS_REGION", value = var.aws_region },
        { name = "DYNAMODB_RECOMMENDATIONS_TABLE", value = aws_dynamodb_table.recommendations.name }
      ]
      secrets = [
        { name = "JWT_SECRET", valueFrom = "${aws_secretsmanager_secret.app_secrets.arn}:JWT_SECRET::" }
      ]
    }
  }
}

resource "aws_ecs_task_definition" "services" {
  for_each = local.services

  family                   = "activityual-${each.value.name}"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = "256"
  memory                   = "512"
  execution_role_arn       = aws_iam_role.ecs_execution_role.arn
  task_role_arn            = aws_iam_role.ecs_task_role.arn

  container_definitions = jsonencode([
    {
      name      = each.value.name
      image     = "${aws_ecr_repository.services[each.value.name].repository_url}:${var.image_tag}"
      essential = true
      portMappings = [
        {
          containerPort = each.value.port
          hostPort      = each.value.port
        }
      ]
      environment = each.value.env
      secrets     = each.value.secrets
      logConfiguration = {
        logDriver = "awslogs"
        options = {
          "awslogs-group"         = aws_cloudwatch_log_group.ecs_logs.name
          "awslogs-region"        = var.aws_region
          "awslogs-stream-prefix" = each.value.name
        }
      }
    }
  ])
}

resource "aws_ecs_service" "services" {
  for_each = local.services

  name            = each.value.name
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.services[each.key].arn
  desired_count   = 2
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = aws_subnet.private_app[*].id
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = false
  }

  load_balancer {
    target_group_arn = each.value.target_group
    container_name   = each.value.name
    container_port   = each.value.port
  }

  depends_on = [aws_lb_listener.http]
}

resource "aws_appautoscaling_target" "ecs_targets" {
  for_each = local.services

  max_capacity       = 10
  min_capacity       = 2
  resource_id        = "service/${aws_ecs_cluster.main.name}/${aws_ecs_service.services[each.key].name}"
  scalable_dimension = "ecs:service:DesiredCount"
  service_namespace  = "ecs"
}

resource "aws_appautoscaling_policy" "ecs_cpu" {
  for_each = local.services

  name               = "${each.value.name}-cpu-autoscaling"
  policy_type        = "TargetTrackingScaling"
  resource_id        = aws_appautoscaling_target.ecs_targets[each.key].resource_id
  scalable_dimension = aws_appautoscaling_target.ecs_targets[each.key].scalable_dimension
  service_namespace  = aws_appautoscaling_target.ecs_targets[each.key].service_namespace

  target_tracking_scaling_policy_configuration {
    predefined_metric_specification {
      predefined_metric_type = "ECSServiceAverageCPUUtilization"
    }
    target_value       = 70.0
    scale_in_cooldown  = 300
    scale_out_cooldown = 60
  }
}
