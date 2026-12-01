resource "aws_secretsmanager_secret" "app_secrets" {
  name                    = "activityual/app-secrets"
  recovery_window_in_days = 0
}

resource "aws_secretsmanager_secret_version" "app_secrets_val" {
  secret_id = aws_secretsmanager_secret.app_secrets.id
  secret_string = jsonencode({
    DB_USERNAME = var.db_username
    DB_PASSWORD = var.db_password
    JWT_SECRET  = var.jwt_secret
  })
}

resource "aws_cloudwatch_dashboard" "activityual_dashboard" {
  dashboard_name = "activityual-operations-dashboard"

  dashboard_body = jsonencode({
    widgets = [
      {
        type   = "metric"
        x      = 0
        y      = 0
        width  = 12
        height = 6
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "TargetResponseTime", "LoadBalancer", aws_lb.alb.arn_suffix, { "stat" = "Average" }]
          ]
          period = 60
          region = var.aws_region
          title  = "ALB Latency"
        }
      },
      {
        type   = "metric"
        x      = 12
        y      = 0
        width  = 12
        height = 6
        properties = {
          metrics = [
            ["AWS/ApplicationELB", "HTTPCode_Target_5XX_Count", "LoadBalancer", aws_lb.alb.arn_suffix, { "stat" = "Sum" }],
            ["AWS/ApplicationELB", "HTTPCode_Target_4XX_Count", "LoadBalancer", aws_lb.alb.arn_suffix, { "stat" = "Sum" }]
          ]
          period = 60
          region = var.aws_region
          title  = "HTTP 4XX and 5XX Errors"
        }
      },
      {
        type   = "metric"
        x      = 0
        y      = 6
        width  = 12
        height = 6
        properties = {
          metrics = [
            ["AWS/ECS", "CPUUtilization", "ClusterName", aws_ecs_cluster.main.name, { "stat" = "Average" }],
            ["AWS/ECS", "MemoryUtilization", "ClusterName", aws_ecs_cluster.main.name, { "stat" = "Average" }]
          ]
          period = 60
          region = var.aws_region
          title  = "ECS Cluster Resource Utilization"
        }
      },
      {
        type   = "metric"
        x      = 12
        y      = 6
        width  = 12
        height = 6
        properties = {
          metrics = [
            ["AWS/Lambda", "Invocations", "FunctionName", aws_lambda_function.analytics_processor.function_name, { "stat" = "Sum" }],
            ["AWS/Lambda", "Errors", "FunctionName", aws_lambda_function.analytics_processor.function_name, { "stat" = "Sum" }]
          ]
          period = 60
          region = var.aws_region
          title  = "Lambda Invocations and Errors"
        }
      }
    ]
  })
}

resource "aws_cloudwatch_metric_alarm" "alb_5xx_alarm" {
  alarm_name          = "activityual-high-5xx-errors"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "HTTPCode_Target_5XX_Count"
  namespace           = "AWS/ApplicationELB"
  period              = 60
  statistic           = "Sum"
  threshold           = 10
  alarm_description   = "Alarm when target 5XX error count exceeds 10 per minute"

  dimensions = {
    LoadBalancer = aws_lb.alb.arn_suffix
  }
}

resource "aws_cloudwatch_metric_alarm" "alb_latency_alarm" {
  alarm_name          = "activityual-high-latency"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods  = 2
  metric_name         = "TargetResponseTime"
  namespace           = "AWS/ApplicationELB"
  period              = 60
  statistic           = "Average"
  threshold           = 1.5
  alarm_description   = "Alarm when average target response time exceeds 1.5 seconds"

  dimensions = {
    LoadBalancer = aws_lb.alb.arn_suffix
  }
}
