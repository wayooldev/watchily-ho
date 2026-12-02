import type { IconType } from "react-icons";

/** Local Prime Video mark — react-icons dropped SiAmazonprime / SiPrimevideo. */
export const PrimeVideoIcon: IconType = (props) => {
  const { size = "1em", color = "currentColor", title, ...rest } = props;
  return (
    <svg
      stroke="currentColor"
      fill="currentColor"
      strokeWidth="0"
      viewBox="0 0 24 24"
      height={size}
      width={size}
      color={color}
      xmlns="http://www.w3.org/2000/svg"
      {...rest}
    >
      {title ? <title>{title}</title> : null}
      <path d="M3.5 7.5h2.2c1.6 0 2.6.9 2.6 2.2 0 1.1-.6 1.9-1.5 2.2l1.8 2.9h-1.7l-1.6-2.7H5.2v2.7H3.5V7.5zm1.7 3.4h.6c.7 0 1.1-.3 1.1-.9s-.4-.9-1.1-.9h-.6v1.8zM10.2 7.5h1.8l1.5 4.3 1.5-4.3h1.8L14.2 15h-1.7l-2.3-7.5zM18.1 7.5h1.7v7.5h-1.7V7.5z" />
      <path
        d="M2.2 17.2c2.4 1.4 5.1 2.1 7.9 2.1 3.2 0 6.3-.9 9-2.5.3-.2.6.2.4.5-1.9 2.5-5 4-8.4 4-3.5 0-6.7-1.6-8.7-4.1-.2-.3.1-.7.4-.5.3.2.6.3.9.5-.2 0-.3 0-.5 0z"
        opacity="0.85"
      />
    </svg>
  );
};
